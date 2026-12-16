#!/usr/bin/env python3
"""Captures a new docs/aws-emulator page for a service from its Smithy model and a running AWS Emulator.

A page has the service's wire protocol facts, a curl example, an end-to-end walkthrough (the steps are
defined in PAGES below, each built from the responses of earlier steps), and every operation of the model
called once with placeholder values for its required members. Requests are serialized from the model for
awsJson1_0, awsJson1_1, restJson1, restXml and awsQuery, signed and sent with the helpers of
recapture-emulator-docs.py, and redacted and explained the same way, so that script can recapture the new
pages later like the others.

Start from an empty emulator (docker restart <container>), then:
  scripts/capture-emulator-pages.py --emulator-version 1.0.1031 kms cloudwatch-logs ...
  scripts/capture-emulator-pages.py --walkthrough-only kms        # print the walkthrough answers, write nothing
"""
import argparse, base64, datetime, html, http.client, importlib.util, io, json, re, sys, time, urllib.parse, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODELS = ROOT / "aws-models"
_spec = importlib.util.spec_from_file_location("recapture", ROOT / "scripts" / "recapture-emulator-docs.py")
rc = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(rc)

ACCOUNT, REGION = "000000000000", rc.REGION


# ------------------------------------------------------------------------------------------------ model

class Model:
    def __init__(self, name):
        self.shapes = json.loads((MODELS / name / f"{name}.json").read_text())["shapes"]
        self.service_id, self.service = next((k, v) for k, v in self.shapes.items() if v["type"] == "service")
        t = self.service.get("traits", {})
        self.protocol = next(k.split("#")[1] for k in t if k.startswith("aws.protocols#"))
        api = t.get("aws.api#service", {})
        self.sdk_id, self.endpoint_prefix = api.get("sdkId"), api.get("endpointPrefix")
        self.arn_namespace = api.get("arnNamespace") or self.endpoint_prefix
        self.signing = t.get("aws.auth#sigv4", {}).get("name")
        self.title = t.get("smithy.api#title", self.sdk_id)
        self.version = self.service.get("version")
        self.xml_ns = t.get("smithy.api#xmlNamespace", {}).get("uri")
        self.ops = {}
        for o in self.service.get("operations", []): self._add(o["target"])
        for r in self.service.get("resources", []): self._resource(r["target"])

    def _add(self, sid): self.ops[sid.split("#")[1]] = sid

    def _resource(self, rid):
        r = self.shapes[rid]
        for k in ("create", "put", "read", "update", "delete", "list"):
            if k in r: self._add(r[k]["target"])
        for o in r.get("operations", []) + r.get("collectionOperations", []): self._add(o["target"])
        for c in r.get("resources", []): self._resource(c["target"])

    def shape(self, sid):
        if sid.startswith("smithy.api#"):
            prim = sid.split("#")[1]
            return {"type": {"PrimitiveBoolean": "boolean", "PrimitiveInteger": "integer", "PrimitiveLong": "long",
                             "Unit": "structure"}.get(prim, prim.lower())}
        return self.shapes[sid]

    def input_of(self, op):
        o = self.shapes[self.ops[op]]
        return o.get("input", {}).get("target", "smithy.api#Unit")

    def doc(self, op):
        d = self.shapes[self.ops[op]].get("traits", {}).get("smithy.api#documentation", "")
        text = html.unescape(re.sub(r"<[^>]+>", "", d)).strip()
        text = re.sub(r"\s+", " ", text)
        m = re.match(r"(.+?\.)(\s|$)", text)
        return (m.group(1) if m else text) or f"Calls {op}."


# ------------------------------------------------------------------------------------------------ placeholders

def placeholder(m, sid, name="", depth=0):
    s, t = m.shape(sid), m.shape(sid)["type"]
    traits = s.get("traits", {})
    if t == "enum": return next(iter(s["members"].values()))["traits"]["smithy.api#enumValue"]
    if t == "intEnum": return next(iter(s["members"].values()))["traits"]["smithy.api#enumValue"]
    if t == "string":
        if "smithy.api#enum" in traits: return traits["smithy.api#enum"][0]["value"]
        if name.lower().endswith("arn"): return f"arn:aws:{m.arn_namespace}:{REGION}:{ACCOUNT}:example/example"
        v, ln = "example", traits.get("smithy.api#length", {})
        if ln.get("min", 0) > len(v): v += "x" * (ln["min"] - len(v))
        if "max" in ln and ln["max"] < len(v): v = v[:ln["max"]]
        return v
    if t in ("integer", "long", "short", "byte", "float", "double", "bigInteger", "bigDecimal"):
        r = traits.get("smithy.api#range", {})
        v = max(1, r.get("min", 1))
        return min(v, r["max"]) if "max" in r else v
    if t == "boolean": return False
    if t == "timestamp": return datetime.datetime(2026, 1, 1, tzinfo=datetime.timezone.utc)
    if t == "blob": return b"example"
    if t == "document": return {}
    if t in ("list", "set"):
        return [] if depth > 6 else [placeholder(m, s["member"]["target"], name, depth + 1)]
    if t == "map":
        return {} if depth > 6 else {"example": placeholder(m, s["value"]["target"], name, depth + 1)}
    if t == "union":
        k, mem = next(iter(s["members"].items()))
        return {k: placeholder(m, mem["target"], k, depth + 1)}
    if t == "structure":
        if depth > 6: return {}
        return {k: placeholder(m, mem["target"], k, depth + 1) for k, mem in s.get("members", {}).items()
                if "smithy.api#required" in mem.get("traits", {})}
    return "example"


# ------------------------------------------------------------------------------------------------ serialization

def ts_iso(v): return v.strftime("%Y-%m-%dT%H:%M:%SZ")


def to_json(m, sid, v, rest):
    s = m.shape(sid)
    t = s["type"]
    if t == "timestamp":
        if isinstance(v, datetime.datetime):
            fmt = s.get("traits", {}).get("smithy.api#timestampFormat")
            return ts_iso(v) if fmt == "date-time" else int(v.timestamp())
        return v
    if t == "blob": return base64.b64encode(v).decode() if isinstance(v, bytes) else v
    if t in ("list", "set"): return [to_json(m, s["member"]["target"], x, rest) for x in v]
    if t == "map": return {k: to_json(m, s["value"]["target"], x, rest) for k, x in v.items()}
    if t in ("structure", "union"):
        out = {}
        for k, x in v.items():
            mem = s["members"][k]
            key = mem.get("traits", {}).get("smithy.api#jsonName", k) if rest else k
            out[key] = to_json(m, mem["target"], x, rest)
        return out
    return v


def to_xml(m, sid, v, name, ns=None):
    s = m.shape(sid)
    t = s["type"]
    attr = f' xmlns="{ns}"' if ns else ""
    if t in ("list", "set"):
        mem = s["member"]
        child = mem.get("traits", {}).get("smithy.api#xmlName", "member")
        return f"<{name}{attr}>" + "".join(to_xml(m, mem["target"], x, child) for x in v) + f"</{name}>"
    if t == "map":
        return f"<{name}{attr}>" + "".join(
            f"<entry><key>{html.escape(k)}</key>{to_xml(m, s['value']['target'], x, 'value')}</entry>" for k, x in v.items()
        ) + f"</{name}>"
    if t in ("structure", "union"):
        inner = ""
        for k, x in v.items():
            mem = s["members"][k]
            inner += to_xml(m, mem["target"], x, mem.get("traits", {}).get("smithy.api#xmlName", k))
        return f"<{name}{attr}>{inner}</{name}>"
    if t == "timestamp" and isinstance(v, datetime.datetime): v = ts_iso(v)
    if t == "blob" and isinstance(v, bytes): v = base64.b64encode(v).decode()
    if t == "boolean": v = "true" if v else "false"
    return f"<{name}{attr}>{html.escape(str(v), quote=False)}</{name}>"


def to_query(m, sid, v, prefix, out):
    s = m.shape(sid)
    t = s["type"]
    if t in ("list", "set"):
        flat = "smithy.api#xmlFlattened" in s.get("traits", {})
        for i, x in enumerate(v, 1):
            to_query(m, s["member"]["target"], x, f"{prefix}.{i}" if flat else f"{prefix}.member.{i}", out)
    elif t == "map":
        for i, (k, x) in enumerate(v.items(), 1):
            out.append((f"{prefix}.entry.{i}.key", k))
            to_query(m, s["value"]["target"], x, f"{prefix}.entry.{i}.value", out)
    elif t in ("structure", "union"):
        for k, x in v.items():
            mem = s["members"][k]
            key = mem.get("traits", {}).get("smithy.api#xmlName", k)
            to_query(m, mem["target"], x, f"{prefix}.{key}" if prefix else key, out)
    elif t == "timestamp" and isinstance(v, datetime.datetime): out.append((prefix, ts_iso(v)))
    elif t == "blob": out.append((prefix, base64.b64encode(v).decode() if isinstance(v, bytes) else v))
    elif t == "boolean": out.append((prefix, "true" if v else "false"))
    else: out.append((prefix, str(v)))


def scalar_text(m, sid, v):
    t = m.shape(sid)["type"]
    if t == "timestamp" and isinstance(v, datetime.datetime): return ts_iso(v)
    if t == "boolean": return "true" if v else "false"
    return str(v)


def serialize(m, op, value):
    """(method, target, headers, body bytes) for one call, as an SDK would send it."""
    in_id = m.input_of(op)
    if m.protocol.startswith("awsJson"):
        ct = "application/x-amz-json-1.0" if m.protocol == "awsJson1_0" else "application/x-amz-json-1.1"
        body = json.dumps(to_json(m, in_id, value, False), separators=(",", ":"), ensure_ascii=False)
        return "POST", "/", [("Content-Type", ct), ("X-Amz-Target", f"{m.service_id.split('#')[1]}.{op}")], body.encode()
    if m.protocol == "awsQuery":
        pairs = [("Action", op), ("Version", m.version)]
        to_query(m, in_id, value, "", pairs)
        body = "&".join(f"{rc.enc(k)}={rc.enc(v)}" for k, v in pairs)
        return "POST", "/", [("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")], body.encode()

    # restJson1 / restXml: HTTP bindings
    http_t = m.shapes[m.ops[op]]["traits"]["smithy.api#http"]
    uri, query, headers, payload, body_members = http_t["uri"], [], [], None, {}
    path, _, fixed_query = uri.partition("?")
    s = m.shape(in_id)
    for k, x in value.items():
        mem = s["members"][k]
        tr = mem.get("traits", {})
        if "smithy.api#httpLabel" in tr:
            text = scalar_text(m, mem["target"], x)
            if "{" + k + "+}" in path: path = path.replace("{" + k + "+}", rc.enc(text, safe="-_.~/"))
            else: path = path.replace("{" + k + "}", rc.enc(text))
        elif "smithy.api#httpQuery" in tr:
            items = x if isinstance(x, list) else [x]
            for i in items: query.append((tr["smithy.api#httpQuery"], scalar_text(m, m.shape(mem["target"]).get("member", {}).get("target", mem["target"]), i)))
        elif "smithy.api#httpQueryParams" in tr:
            query += list(x.items())
        elif "smithy.api#httpHeader" in tr:
            headers.append((tr["smithy.api#httpHeader"], scalar_text(m, mem["target"], x)))
        elif "smithy.api#httpPrefixHeaders" in tr:
            headers += [(tr["smithy.api#httpPrefixHeaders"] + hk, hv) for hk, hv in x.items()]
        elif "smithy.api#httpPayload" in tr:
            payload = (k, mem, x)
        else:
            body_members[k] = x
    # The SDKs call some APIs under a path of the endpoint, such as a WebSocket API's stage.
    target = getattr(m, "base_path", "") + path + ("?" + fixed_query if fixed_query else "")
    if query:
        target += ("&" if "?" in target else "?") + "&".join(f"{rc.enc(a)}={rc.enc(b)}" for a, b in query)
    body = b""
    has_ct = any(k.lower() == "content-type" for k, _ in headers)
    if payload:
        k, mem, x = payload
        pt = m.shape(mem["target"])
        if pt["type"] == "blob":
            body = x if isinstance(x, bytes) else str(x).encode()
            (None if has_ct else headers.insert(0, ("Content-Type", pt.get("traits", {}).get("smithy.api#mediaType", "application/octet-stream"))))
        elif pt["type"] == "string":
            body = str(x).encode()
            (None if has_ct else headers.insert(0, ("Content-Type", "text/plain")))
        elif m.protocol == "restJson1":
            body = json.dumps(to_json(m, mem["target"], x, True), separators=(",", ":"), ensure_ascii=False).encode()
            (None if has_ct else headers.insert(0, ("Content-Type", "application/json")))
        else:
            name = mem.get("traits", {}).get("smithy.api#xmlName") or pt.get("traits", {}).get("smithy.api#xmlName") \
                or mem["target"].split("#")[1]
            ns = mem.get("traits", {}).get("smithy.api#xmlNamespace", {}).get("uri") or m.xml_ns
            body = to_xml(m, mem["target"], x, name, ns).encode()
            (None if has_ct else headers.insert(0, ("Content-Type", "application/xml")))
    elif body_members:
        if m.protocol == "restJson1":
            body = json.dumps(to_json(m, in_id, body_members, True), separators=(",", ":"), ensure_ascii=False).encode()
            (None if has_ct else headers.insert(0, ("Content-Type", "application/json")))
        else:
            name = s.get("traits", {}).get("smithy.api#xmlName", in_id.split("#")[1])
            body = to_xml(m, in_id, body_members, name, m.xml_ns).encode()
            (None if has_ct else headers.insert(0, ("Content-Type", "application/xml")))
    return http_t["method"], target, headers, body


# ------------------------------------------------------------------------------------------------ sending

class Session:
    def __init__(self):
        self.conn = http.client.HTTPSConnection(rc.HOST, rc.PORT, context=rc.CTX, timeout=60)
        self.st = rc.State()
        self.st.real_secrets.add(rc.DEMO_PASSWORD)  # the walkthroughs' passwords never show

    def call(self, m, op, value):
        method, target, headers, body = serialize(m, op, value)
        hs = rc.sign(method, target, headers, body, m.signing, datetime.datetime.now(datetime.timezone.utc))
        try:
            r = rc.send(self.conn, method, target, hs, body)
        except (http.client.HTTPException, OSError):
            self.conn.close()
            self.conn = http.client.HTTPSConnection(rc.HOST, rc.PORT, context=rc.CTX, timeout=60)
            r = rc.send(self.conn, method, target, hs, body)
        ct = next((v for k, v in headers if k.lower() == "content-type"), None)
        return {"method": method, "target": target, "headers": hs, "body": body.decode("utf-8", "replace"), "ct": ct, "resp": r}

    def render(self, x, limit):
        req = [f"{x['method']} {x['target']} HTTP/1.1"] + [f"{k}: {rc.redact_header(k, v)}" for k, v in x["headers"]]
        rb = rc.redact_text(rc.pretty(x["body"], x["ct"]), self.st)  # whole: recapture sends it again
        r = x["resp"]
        rct = next((v for k, v in r["headers"] if k.lower() == "content-type"), "")
        resp = [f"{r['version']} {r['status']} {r['reason']}"] + [f"{k}: {rc.redact_header(k, v)}" for k, v in r["headers"]]
        sb = rc.truncate(rc.redact_text(rc.pretty(r["body"].decode("utf-8", "replace"), rct), self.st), limit)
        fix = lambda t: rc.redact_text(t, self.st)
        return (fix("\n".join(req) + ("\n\n" + rb if rb else "")), fix("\n".join(resp) + ("\n\n" + sb if sb else "")))


def parsed(x):
    """The response as data: JSON or XML (as recapture's xml_to_obj), with headers under '__headers'."""
    t = rc.tree(x["resp"]["body"])
    out = t if isinstance(t, dict) else {"__value": t}
    out = dict(out)
    out["__headers"] = {k.lower(): v for k, v in x["resp"]["headers"]}
    return out


def find(obj, key):
    """The first value under `key`, searching depth first; XML lists of one element are unwrapped."""
    if isinstance(obj, dict):
        if key in obj:
            v = obj[key]
            return v[0] if isinstance(v, list) and len(v) == 1 and not isinstance(v[0], (dict, list)) else v
        for v in obj.values():
            r = find(v, key)
            if r is not None: return r
    elif isinstance(obj, list):
        for v in obj:
            r = find(v, key)
            if r is not None: return r
    return None


# ------------------------------------------------------------------------------------------------ walkthroughs

def lambda_zip():
    """A deterministic deployment package: one Python handler."""
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as z:
        info = zipfile.ZipInfo("index.py", date_time=(2026, 1, 1, 0, 0, 0))
        z.writestr(info, "def handler(event, context):\n    return {'hello': event.get('name', 'world')}\n")
    return buf.getvalue()


CF_TEMPLATE = json.dumps({
    "AWSTemplateFormatVersion": "2010-09-09",
    "Description": "docs demo: one SQS queue",
    "Parameters": {"QueueName": {"Type": "String", "Default": "docs-demo-cfn-queue"}},
    "Resources": {"Queue": {"Type": "AWS::SQS::Queue", "Properties": {"QueueName": {"Ref": "QueueName"},
                                                                     "VisibilityTimeout": 60}}},
    "Outputs": {"QueueUrl": {"Value": {"Ref": "Queue"}}},
}, separators=(",", ":"))


def distribution_config(ref, enabled=True, etc=None, update=False):
    # An update must give SmoothStreaming and Compress (emulator 1.0.1285); a create may leave them out.
    smooth = {"SmoothStreaming": False, "Compress": False} if update else {}
    return {
        "CallerReference": ref,
        "Comment": "docs demo",
        "PriceClass": "PriceClass_100",
        "Enabled": enabled,
        "Origins": {"Quantity": 1, "Items": [{
            "Id": "app-alb",
            "DomainName": "app-alb-123456789.us-east-1.elb.amazonaws.com",
            "CustomOriginConfig": {"HTTPPort": 80, "HTTPSPort": 443, "OriginProtocolPolicy": "https-only"},
        }]},
        "DefaultCacheBehavior": {
            "TargetOriginId": "app-alb",
            "ViewerProtocolPolicy": "redirect-to-https",
            **smooth,
            "CachePolicyId": "658327ea-f89d-4fab-a63d-7e88639e58f6",
        },
    }


# Each step: (model, operation, explanation, input built from the earlier steps' parsed responses `r`).
PAGES = {
    "kms": {
        "model": "kms", "curl": ("ListKeys", {}),
        "intro": "Create a symmetric key and an alias, encrypt and decrypt with it, generate a data key for "
                 "envelope encryption, then schedule the key's deletion.",
        "steps": [
            ("kms", "CreateKey", "A symmetric encryption key, the default kind.",
             lambda r: {"Description": "docs demo key", "KeyUsage": "ENCRYPT_DECRYPT", "KeySpec": "SYMMETRIC_DEFAULT",
                        "Tags": [{"TagKey": "app", "TagValue": "docs-demo"}]}),
            ("kms", "CreateAlias", "A friendly name that applications use instead of the key id.",
             lambda r: {"AliasName": "alias/docs-demo", "TargetKeyId": find(r[1], "KeyId")}),
            ("kms", "DescribeKey", "The key, looked up by its alias.",
             lambda r: {"KeyId": "alias/docs-demo"}),
            ("kms", "Encrypt", "Up to 4 KB of data, encrypted directly with the key. `Plaintext` is base64 (`hello, world`).",
             lambda r: {"KeyId": "alias/docs-demo", "Plaintext": b"hello, world",
                        "EncryptionContext": {"purpose": "docs-demo"}}),
            ("kms", "Decrypt", "The ciphertext names its key, so `KeyId` is optional; the encryption context must match.",
             lambda r: {"CiphertextBlob": find(r[4], "CiphertextBlob"), "EncryptionContext": {"purpose": "docs-demo"}}),
            ("kms", "GenerateDataKeyWithoutPlaintext",
             "Envelope encryption: a data key encrypted under the KMS key, to store next to the data it will "
             "encrypt. Decrypt it later to get the plaintext key; this variant never returns it.",
             lambda r: {"KeyId": "alias/docs-demo", "KeySpec": "AES_256"}),
            ("kms", "ListAliases", "The alias, and the AWS managed aliases.",
             lambda r: {"KeyId": find(r[1], "KeyId")}),
            ("kms", "DeleteAlias", "", lambda r: {"AliasName": "alias/docs-demo"}),
            ("kms", "ScheduleKeyDeletion", "Keys are never deleted at once: the waiting period is 7 to 30 days.",
             lambda r: {"KeyId": find(r[1], "KeyId"), "PendingWindowInDays": 7}),
        ],
    },
    "cloudwatch-logs": {
        "model": "cloudwatch-logs", "curl": ("DescribeLogGroups", {}),
        "intro": "Create a log group with a retention period and a log stream, write events, read them back "
                 "and filter them, add a metric filter, then delete the group.",
        "steps": [
            ("cloudwatch-logs", "CreateLogGroup", "", lambda r: {"logGroupName": "/docs-demo/api", "tags": {"app": "docs-demo"}}),
            ("cloudwatch-logs", "PutRetentionPolicy", "Without one, events are kept forever.",
             lambda r: {"logGroupName": "/docs-demo/api", "retentionInDays": 14}),
            ("cloudwatch-logs", "CreateLogStream", "One stream per source, such as an ECS task.",
             lambda r: {"logGroupName": "/docs-demo/api", "logStreamName": "task-1"}),
            ("cloudwatch-logs", "PutLogEvents", "Timestamps are milliseconds since the epoch, in order.",
             lambda r: {"logGroupName": "/docs-demo/api", "logStreamName": "task-1", "logEvents": [
                 {"timestamp": LOG_T0, "message": '{"level":"INFO","msg":"started"}'},
                 {"timestamp": LOG_T0 + 1000, "message": '{"level":"ERROR","msg":"payment failed","orderId":"o-42"}'},
                 {"timestamp": LOG_T0 + 2000, "message": '{"level":"INFO","msg":"order shipped","orderId":"o-41"}'}]}),
            ("cloudwatch-logs", "GetLogEvents", "One stream, oldest first.",
             lambda r: {"logGroupName": "/docs-demo/api", "logStreamName": "task-1", "startFromHead": True}),
            ("cloudwatch-logs", "FilterLogEvents", "Across every stream of the group, with a JSON filter pattern.",
             lambda r: {"logGroupName": "/docs-demo/api", "filterPattern": '{ $.level = "ERROR" }'}),
            ("cloudwatch-logs", "PutMetricFilter", "Turns matching events into a CloudWatch metric, for an alarm.",
             lambda r: {"logGroupName": "/docs-demo/api", "filterName": "errors", "filterPattern": '{ $.level = "ERROR" }',
                        "metricTransformations": [{"metricName": "Errors", "metricNamespace": "DocsDemo", "metricValue": "1"}]}),
            ("cloudwatch-logs", "DescribeLogGroups", "", lambda r: {"logGroupNamePrefix": "/docs-demo"}),
            ("cloudwatch-logs", "DeleteLogGroup", "Deletes its streams and events too.", lambda r: {"logGroupName": "/docs-demo/api"}),
        ],
    },
    "lambda": {
        "model": "lambda", "curl": ("ListFunctions", {}),
        "intro": "Create a role and a Python function from a zip, invoke it, publish a version, alias it, "
                 "then delete the function and the role.",
        "steps": [
            ("iam", "CreateRole", "The execution role Lambda assumes to run the function.",
             lambda r: {"RoleName": "docs-demo-lambda", "AssumeRolePolicyDocument": json.dumps(
                 {"Version": "2012-10-17", "Statement": [{"Effect": "Allow", "Principal": {"Service": "lambda.amazonaws.com"},
                                                          "Action": "sts:AssumeRole"}]}, separators=(",", ":"))}),
            ("lambda", "CreateFunction", "`ZipFile` is the deployment package, base64: one `index.py` with a `handler` function.",
             lambda r: {"FunctionName": "docs-demo-hello", "Runtime": "python3.13", "Handler": "index.handler",
                        "Role": find(r[1], "Arn"), "Code": {"ZipFile": lambda_zip()}, "Timeout": 10, "MemorySize": 256,
                        "Environment": {"Variables": {"STAGE": "docs"}}}),
            ("lambda", "GetFunction", "The configuration, and a presigned link to the code.",
             lambda r: {"FunctionName": "docs-demo-hello"}),
            ("lambda", "Invoke", "A synchronous call; the payload is the event.",
             lambda r: {"FunctionName": "docs-demo-hello", "Payload": b'{"name":"docs"}'}),
            ("lambda", "PublishVersion", "An immutable snapshot of the code and configuration.",
             lambda r: {"FunctionName": "docs-demo-hello", "Description": "first release"}),
            ("lambda", "CreateAlias", "A stable name that points at a version, for callers and deployments.",
             lambda r: {"FunctionName": "docs-demo-hello", "Name": "live", "FunctionVersion": find(r[5], "Version")}),
            ("lambda", "ListFunctions", "", lambda r: {}),
            ("lambda", "DeleteFunction", "Deletes every version and alias.", lambda r: {"FunctionName": "docs-demo-hello"}),
            ("iam", "DeleteRole", "", lambda r: {"RoleName": "docs-demo-lambda"}),
        ],
    },
    "dynamodb-streams": {
        "model": "dynamodb-streams", "curl": ("ListStreams", {}),
        "intro": "Create a DynamoDB table with a stream, write and change an item, then read the changes from "
                 "the stream: find the stream, its shard, an iterator, and the records. Finally delete the table.",
        "steps": [
            ("dynamodb", "CreateTable", "`StreamSpecification` turns the stream on; `NEW_AND_OLD_IMAGES` records the "
                                        "item before and after each change.",
             lambda r: {"TableName": "docs-demo-orders", "BillingMode": "PAY_PER_REQUEST",
                        "AttributeDefinitions": [{"AttributeName": "orderId", "AttributeType": "S"}],
                        "KeySchema": [{"AttributeName": "orderId", "KeyType": "HASH"}],
                        "StreamSpecification": {"StreamEnabled": True, "StreamViewType": "NEW_AND_OLD_IMAGES"}}),
            ("dynamodb", "PutItem", "An insert: the stream gets an `INSERT` record.",
             lambda r: {"TableName": "docs-demo-orders", "Item": {"orderId": {"S": "o-1"}, "status": {"S": "NEW"}}}),
            ("dynamodb", "UpdateItem", "A change: a `MODIFY` record with both images.",
             lambda r: {"TableName": "docs-demo-orders", "Key": {"orderId": {"S": "o-1"}},
                        "UpdateExpression": "SET #s = :s", "ExpressionAttributeNames": {"#s": "status"},
                        "ExpressionAttributeValues": {":s": {"S": "PAID"}}}),
            ("dynamodb-streams", "ListStreams", "The table's stream ARN.", lambda r: {"TableName": "docs-demo-orders"}),
            ("dynamodb-streams", "DescribeStream", "The shards; a new table has one.",
             lambda r: {"StreamArn": find(r[4], "StreamArn")}, lambda p: find(p, "ShardId") is not None),
            ("dynamodb-streams", "GetShardIterator", "`TRIM_HORIZON` starts at the oldest record still kept (24 hours).",
             lambda r: {"StreamArn": find(r[4], "StreamArn"), "ShardId": find(r[5], "ShardId"),
                        "ShardIteratorType": "TRIM_HORIZON"}),
            ("dynamodb-streams", "GetRecords", "The changes, in order, and the iterator for the next call.",
             lambda r: {"ShardIterator": find(r[6], "ShardIterator")}),
            ("dynamodb", "DeleteTable", "", lambda r: {"TableName": "docs-demo-orders"}),
        ],
    },
    "cloudfront": {
        "model": "cloudfront", "curl": ("ListDistributions", {}),
        "intro": "Create a distribution in front of a load balancer, read it, invalidate a path, disable it "
                 "(a distribution must be disabled before it is deleted), then delete it. Updates and deletes "
                 "send the `ETag` of the last read as `If-Match`.",
        "steps": [
            ("cloudfront", "CreateDistribution",
             "The origin is the load balancer; the cache policy is AWS's managed `CachingOptimized`.",
             lambda r: {"DistributionConfig": distribution_config("docs-demo-1")}),
            ("cloudfront", "GetDistribution", "", lambda r: {"Id": find(r[1], "Id")}),
            ("cloudfront", "CreateInvalidation", "Removes cached copies of the paths before they expire.",
             lambda r: {"DistributionId": find(r[1], "Id"), "InvalidationBatch": {
                 "Paths": {"Quantity": 1, "Items": ["/index.html"]}, "CallerReference": "docs-demo-inv-1"}}),
            ("cloudfront", "GetDistributionConfig", "The config to change, with its current `ETag`.",
             lambda r: {"Id": find(r[1], "Id")}),
            ("cloudfront", "UpdateDistribution", "The whole config again, with `Enabled` false. An update must also "
             "give `SmoothStreaming` and `Compress`, which the create could leave out.",
             lambda r: {"Id": find(r[1], "Id"), "IfMatch": r[4]["__headers"].get("etag"),
                        "DistributionConfig": distribution_config("docs-demo-1", enabled=False, update=True)}),
            ("cloudfront", "DeleteDistribution", "", lambda r: {"Id": find(r[1], "Id"),
                                                                       "IfMatch": r[5]["__headers"].get("etag")}),
        ],
    },
    "acm": {
        "model": "acm", "curl": ("ListCertificates", {}),
        "intro": "Request a certificate validated through DNS, read the DNS record that proves you own the domain, "
                 "tag it, list it, then delete it.",
        "steps": [
            ("acm", "RequestCertificate", "Public certificates for CloudFront must be requested in `us-east-1`.",
             lambda r: {"DomainName": "api.docs-demo.example.com", "ValidationMethod": "DNS",
                        "SubjectAlternativeNames": ["www.docs-demo.example.com"], "IdempotencyToken": "docsdemo1"}),
            ("acm", "DescribeCertificate", "`ResourceRecord` is the CNAME to create in the domain's zone.",
             lambda r: {"CertificateArn": find(r[1], "CertificateArn")}),
            ("acm", "AddTagsToCertificate", "", lambda r: {"CertificateArn": find(r[1], "CertificateArn"),
                                                          "Tags": [{"Key": "app", "Value": "docs-demo"}]}),
            ("acm", "ListCertificates", "", lambda r: {}),
            ("acm", "DeleteCertificate", "Refused while a load balancer or distribution still uses it.",
             lambda r: {"CertificateArn": find(r[1], "CertificateArn")}),
        ],
    },
    "cloudformation": {
        "model": "cloudformation", "curl": ("ListStacks", {}),
        "intro": "Validate a template, create a stack from it (one SQS queue), read the stack, its resources and "
                 "events, then delete it.",
        "steps": [
            ("cloudformation", "ValidateTemplate", "The template's parameters and description.",
             lambda r: {"TemplateBody": CF_TEMPLATE}),
            ("cloudformation", "CreateStack", "", lambda r: {"StackName": "docs-demo", "TemplateBody": CF_TEMPLATE,
                                                            "Parameters": [{"ParameterKey": "QueueName",
                                                                            "ParameterValue": "docs-demo-cfn-queue"}],
                                                            "Tags": [{"Key": "app", "Value": "docs-demo"}]}),
            ("cloudformation", "DescribeStacks", "`StackStatus` and the outputs, once the stack is complete.",
             lambda r: {"StackName": "docs-demo"}, lambda p: find(p, "StackStatus") == "CREATE_COMPLETE"),
            ("cloudformation", "DescribeStackResources", "", lambda r: {"StackName": "docs-demo"}),
            ("cloudformation", "DescribeStackEvents", "Newest first.", lambda r: {"StackName": "docs-demo"}),
            ("cloudformation", "DeleteStack", "Deletes the queue too.", lambda r: {"StackName": "docs-demo"}),
        ],
    },
    "bedrock": {
        "model": "bedrock", "curl": ("ListFoundationModels", {}),
        "intro": "Find a model, read its details, call it through Bedrock Runtime's `Converse`, then create and "
                 "delete a guardrail.",
        "steps": [
            ("bedrock", "ListFoundationModels", "Filtered to text models from one provider.",
             lambda r: {"byProvider": "Amazon", "byOutputModality": "TEXT"}),
            ("bedrock", "GetFoundationModel", "", lambda r: {"modelIdentifier": BEDROCK_MODEL}),
            ("bedrock-runtime", "Converse",
             "The model-independent chat API. Newer models are called through a cross-region inference profile "
             "(`us.` before the model id), not on demand by the model id itself. The emulator runs no model: "
             "it answers with a fixed message and plausible token counts.",
             lambda r: {"modelId": "us." + BEDROCK_MODEL, "messages": [{"role": "user", "content": [{"text": "Say hello in one word."}]}],
                        "inferenceConfig": {"maxTokens": 20, "temperature": 0.0}}),
            ("bedrock", "CreateGuardrail", "Filters harmful content in prompts and answers.",
             lambda r: {"name": "docs-demo", "blockedInputMessaging": "Sorry, I can't help with that.",
                        "blockedOutputsMessaging": "Sorry, I can't answer that.",
                        "contentPolicyConfig": {"filtersConfig": [{"type": "HATE", "inputStrength": "HIGH", "outputStrength": "HIGH"}]}}),
            ("bedrock", "GetGuardrail", "", lambda r: {"guardrailIdentifier": find(r[4], "guardrailId")}),
            ("bedrock", "DeleteGuardrail", "", lambda r: {"guardrailIdentifier": find(r[4], "guardrailId")}),
        ],
    },
}

PAGES["bedrock-runtime"] = {
    # Not Converse: curl signs the model id's encoded ':' once, where SigV4 wants the path encoded twice.
    "model": "bedrock-runtime", "curl": ("ListAsyncInvokes", {}),
    "intro": "Call a model through the model-independent `Converse` API and through `InvokeModel` with the model's "
             "own request format, and count the tokens of a prompt. The emulator runs no model: it answers with a "
             "fixed message.",
    "steps": [
        ("bedrock-runtime", "Converse", "Messages, a system prompt and inference settings, the same for every model.",
         lambda r: {"modelId": "us.amazon.nova-micro-v1:0",
                    "system": [{"text": "Answer in one short sentence."}],
                    "messages": [{"role": "user", "content": [{"text": "What is an SQS dead-letter queue?"}]}],
                    "inferenceConfig": {"maxTokens": 100, "temperature": 0.2}}),
        ("bedrock-runtime", "InvokeModel", "The body is the model's native request format, here Amazon Nova's.",
         lambda r: {"modelId": "us.amazon.nova-micro-v1:0", "contentType": "application/json", "accept": "application/json",
                    "body": json.dumps({"messages": [{"role": "user", "content": [{"text": "Say hello."}]}],
                                        "inferenceConfig": {"maxTokens": 20}}, separators=(",", ":")).encode()}),
        ("bedrock-runtime", "CountTokens",
         "What a prompt would cost, without running the model. Only some models count tokens (Anthropic's do, "
         "Amazon Nova's don't), so this one asks about Claude Sonnet 4.5.",
         lambda r: {"modelId": "anthropic.claude-sonnet-4-5-20250929-v1:0", "input": {"converse": {
             "messages": [{"role": "user", "content": [{"text": "What is an SQS dead-letter queue?"}]}]}}}),
    ],
}

def assume_role_policy(service):
    """A trust policy that lets one AWS service assume the role."""
    return json.dumps({"Version": "2012-10-17", "Statement": [{"Effect": "Allow", "Principal": {"Service": service},
                                                               "Action": "sts:AssumeRole"}]}, separators=(",", ":"))


# ------------------------------------------------------------------------------------------------ databases

PAGES["dsql"] = {
    "model": "dsql", "curl": ("ListClusters", {}),
    "intro": "Create an Aurora DSQL cluster, look it up, find the VPC endpoint service to reach it privately, "
             "turn off its deletion protection, then delete it.",
    "steps": [
        ("dsql", "CreateCluster", "A single-Region cluster. Deletion protection is on unless you turn it off.",
         lambda r: {"deletionProtectionEnabled": True, "tags": {"app": "docs-demo"}, "clientToken": "docs-demo-1"}),
        ("dsql", "GetCluster", "", lambda r: {"identifier": find(r[1], "identifier")},
         lambda p: find(p, "status") == "ACTIVE"),
        ("dsql", "GetVpcEndpointServiceName", "The PrivateLink service to create an interface endpoint for.",
         lambda r: {"identifier": find(r[1], "identifier")}),
        ("dsql", "ListClusters", "", lambda r: {}),
        ("dsql", "DeleteCluster", "Refused while deletion protection is on.",
         lambda r: {"identifier": find(r[1], "identifier")}),
        ("dsql", "UpdateCluster", "", lambda r: {"identifier": find(r[1], "identifier"), "deletionProtectionEnabled": False}),
        ("dsql", "DeleteCluster", "", lambda r: {"identifier": find(r[1], "identifier")}),
    ],
}

PAGES["keyspaces"] = {
    "model": "keyspaces", "curl": ("ListKeyspaces", {}),
    "intro": "Create a keyspace and a table with a partition key and a clustering column, add a column, "
             "then delete the table and the keyspace.",
    "steps": [
        ("keyspaces", "CreateKeyspace", "", lambda r: {"keyspaceName": "docs_demo", "tags": [{"key": "app", "value": "docs-demo"}]}),
        ("keyspaces", "CreateTable", "Rows of one `user_id` live together, ordered newest first by `event_time`.",
         lambda r: {"keyspaceName": "docs_demo", "tableName": "events", "schemaDefinition": {
             "allColumns": [{"name": "user_id", "type": "text"}, {"name": "event_time", "type": "timestamp"},
                            {"name": "kind", "type": "text"}],
             "partitionKeys": [{"name": "user_id"}],
             "clusteringKeys": [{"name": "event_time", "orderBy": "DESC"}]},
             "capacitySpecification": {"throughputMode": "PAY_PER_REQUEST"}}),
        ("keyspaces", "GetTable", "", lambda r: {"keyspaceName": "docs_demo", "tableName": "events"},
         lambda p: find(p, "status") == "ACTIVE"),
        ("keyspaces", "UpdateTable", "Columns can be added, never removed.",
         lambda r: {"keyspaceName": "docs_demo", "tableName": "events", "addColumns": [{"name": "source", "type": "text"}]}),
        ("keyspaces", "ListTables", "", lambda r: {"keyspaceName": "docs_demo"}),
        ("keyspaces", "DeleteTable", "", lambda r: {"keyspaceName": "docs_demo", "tableName": "events"}),
        ("keyspaces", "DeleteKeyspace", "", lambda r: {"keyspaceName": "docs_demo"}),
    ],
}

PAGES["dax"] = {
    "model": "dax", "curl": ("DescribeClusters", {}),
    "intro": "Create the role DAX uses to reach DynamoDB, a parameter group and a one-node cluster, look the "
             "cluster up, then delete it all.",
    "steps": [
        ("iam", "CreateRole", "DAX calls DynamoDB with this role.",
         lambda r: {"RoleName": "docs-demo-dax", "AssumeRolePolicyDocument": assume_role_policy("dax.amazonaws.com")}),
        ("dax", "CreateParameterGroup", "", lambda r: {"ParameterGroupName": "docs-demo", "Description": "docs demo"}),
        ("dax", "UpdateParameterGroup", "Cached items expire after 10 minutes instead of 5.",
         lambda r: {"ParameterGroupName": "docs-demo", "ParameterNameValues": [
             {"ParameterName": "record-ttl-millis", "ParameterValue": "600000"}]}),
        ("dax", "CreateCluster", "One node: fine for a test, but production wants three for availability.",
         lambda r: {"ClusterName": "docs-demo", "NodeType": "dax.t3.small", "ReplicationFactor": 1,
                    "IamRoleArn": find(r[1], "Arn"), "ParameterGroupName": "docs-demo",
                    "SSESpecification": {"Enabled": True}, "Tags": [{"Key": "app", "Value": "docs-demo"}]}),
        ("dax", "DescribeClusters", "Clients connect to `ClusterDiscoveryEndpoint`.",
         lambda r: {"ClusterNames": ["docs-demo"]}),
        ("dax", "DeleteCluster", "", lambda r: {"ClusterName": "docs-demo"}),
        ("dax", "DeleteParameterGroup", "", lambda r: {"ParameterGroupName": "docs-demo"}),
        ("iam", "DeleteRole", "", lambda r: {"RoleName": "docs-demo-dax"}),
    ],
}

PAGES["memorydb"] = {
    "model": "memorydb", "curl": ("DescribeClusters", {}),
    "intro": "Create a user and an access control list, a one-shard cluster that uses them, look the cluster up, "
             "then delete it all.",
    "steps": [
        ("memorydb", "CreateUser", "A Redis ACL user: the access string allows every key and command.",
         lambda r: {"UserName": "docs-demo", "AccessString": "on ~* &* +@all",
                    "AuthenticationMode": {"Type": "password", "Passwords": [rc.DEMO_PASSWORD]}}),
        ("memorydb", "CreateACL", "", lambda r: {"ACLName": "docs-demo", "UserNames": ["docs-demo"]}),
        ("memorydb", "CreateCluster", "",
         lambda r: {"ClusterName": "docs-demo", "NodeType": "db.t4g.small", "ACLName": "docs-demo",
                    "NumShards": 1, "NumReplicasPerShard": 0, "TLSEnabled": True,
                    "Tags": [{"Key": "app", "Value": "docs-demo"}]}),
        ("memorydb", "DescribeClusters", "Clients connect to `ClusterEndpoint`.",
         lambda r: {"ClusterName": "docs-demo", "ShowShardDetails": True}),
        ("memorydb", "DeleteCluster", "", lambda r: {"ClusterName": "docs-demo"}),
        ("memorydb", "DeleteACL", "", lambda r: {"ACLName": "docs-demo"}),
        ("memorydb", "DeleteUser", "", lambda r: {"UserName": "docs-demo"}),
    ],
}

PAGES["docdb"] = {
    "model": "docdb", "curl": ("DescribeDBClusters", {}),
    "intro": "Create an Amazon DocumentDB cluster and an instance in it, take a snapshot, then delete them.",
    "steps": [
        ("docdb", "CreateDBCluster", "The cluster holds the storage; instances added to it serve queries.",
         lambda r: {"DBClusterIdentifier": "docs-demo", "Engine": "docdb", "MasterUsername": "docsadmin",
                    "MasterUserPassword": rc.DEMO_PASSWORD, "StorageEncrypted": True,
                    "Tags": [{"Key": "app", "Value": "docs-demo"}]}),
        ("docdb", "CreateDBInstance", "", lambda r: {"DBInstanceIdentifier": "docs-demo-1", "DBInstanceClass": "db.t3.medium",
                                                     "Engine": "docdb", "DBClusterIdentifier": "docs-demo"}),
        ("docdb", "DescribeDBClusters", "Applications connect to `Endpoint` for writes and `ReaderEndpoint` for reads.",
         lambda r: {"DBClusterIdentifier": "docs-demo"}),
        ("docdb", "CreateDBClusterSnapshot", "",
         lambda r: {"DBClusterIdentifier": "docs-demo", "DBClusterSnapshotIdentifier": "docs-demo-snap"}),
        ("docdb", "DescribeDBClusterSnapshots", "", lambda r: {"DBClusterSnapshotIdentifier": "docs-demo-snap"}),
        ("docdb", "DeleteDBClusterSnapshot", "", lambda r: {"DBClusterSnapshotIdentifier": "docs-demo-snap"}),
        ("docdb", "DeleteDBInstance", "", lambda r: {"DBInstanceIdentifier": "docs-demo-1"}),
        ("docdb", "DeleteDBCluster", "", lambda r: {"DBClusterIdentifier": "docs-demo", "SkipFinalSnapshot": True}),
    ],
}

PAGES["docdb-elastic"] = {
    "model": "docdb-elastic", "curl": ("ListClusters", {}),
    "intro": "Create an elastic cluster with one shard, take a snapshot, then delete them.",
    "steps": [
        ("docdb-elastic", "CreateCluster", "Capacity is set per shard, in vCPUs.",
         lambda r: {"clusterName": "docs-demo", "adminUserName": "docsadmin", "adminUserPassword": rc.DEMO_PASSWORD,
                    "authType": "PLAIN_TEXT", "shardCapacity": 2, "shardCount": 1, "tags": {"app": "docs-demo"}}),
        ("docdb-elastic", "GetCluster", "", lambda r: {"clusterArn": find(r[1], "clusterArn")},
         lambda p: find(p, "status") == "ACTIVE"),
        ("docdb-elastic", "CreateClusterSnapshot", "",
         lambda r: {"clusterArn": find(r[1], "clusterArn"), "snapshotName": "docs-demo-snap"}),
        ("docdb-elastic", "GetClusterSnapshot", "", lambda r: {"snapshotArn": find(r[3], "snapshotArn")},
         lambda p: find(p, "status") == "ACTIVE"),
        ("docdb-elastic", "DeleteClusterSnapshot", "", lambda r: {"snapshotArn": find(r[3], "snapshotArn")}),
        ("docdb-elastic", "DeleteCluster", "", lambda r: {"clusterArn": find(r[1], "clusterArn")}),
    ],
}

PAGES["neptune"] = {
    "model": "neptune", "curl": ("DescribeDBClusters", {}),
    "intro": "Create a Neptune cluster and an instance in it, add a custom endpoint, then delete them.",
    "steps": [
        ("neptune", "CreateDBCluster", "", lambda r: {"DBClusterIdentifier": "docs-demo", "Engine": "neptune",
                                                      "StorageEncrypted": True, "Tags": [{"Key": "app", "Value": "docs-demo"}]}),
        ("neptune", "CreateDBInstance", "", lambda r: {"DBInstanceIdentifier": "docs-demo-1", "DBInstanceClass": "db.r5.large",
                                                       "Engine": "neptune", "DBClusterIdentifier": "docs-demo"}),
        ("neptune", "DescribeDBClusters", "Gremlin and openCypher clients connect to `Endpoint` on port 8182.",
         lambda r: {"DBClusterIdentifier": "docs-demo"}),
        ("neptune", "CreateDBClusterEndpoint", "A reader endpoint over chosen instances, for example for analytics.",
         lambda r: {"DBClusterIdentifier": "docs-demo", "DBClusterEndpointIdentifier": "docs-demo-analytics",
                    "EndpointType": "READER"}),
        ("neptune", "DescribeDBClusterEndpoints", "", lambda r: {"DBClusterIdentifier": "docs-demo"}),
        ("neptune", "DeleteDBClusterEndpoint", "", lambda r: {"DBClusterEndpointIdentifier": "docs-demo-analytics"}),
        ("neptune", "DeleteDBInstance", "", lambda r: {"DBInstanceIdentifier": "docs-demo-1"}),
        ("neptune", "DeleteDBCluster", "", lambda r: {"DBClusterIdentifier": "docs-demo", "SkipFinalSnapshot": True}),
    ],
}

PAGES["neptune-graph"] = {
    "model": "neptune-graph", "curl": ("ListGraphs", {}),
    "intro": "Create a Neptune Analytics graph, run an openCypher query on it, take a snapshot, then delete them.",
    "steps": [
        ("neptune-graph", "CreateGraph", "Memory is set in m-NCUs (16 is the smallest); there is no instance to pick.",
         lambda r: {"graphName": "docs-demo", "provisionedMemory": 16, "publicConnectivity": False,
                    "replicaCount": 0, "deletionProtection": False, "tags": {"app": "docs-demo"}}),
        ("neptune-graph", "GetGraph", "", lambda r: {"graphIdentifier": find(r[1], "id")},
         lambda p: find(p, "status") == "AVAILABLE"),
        ("neptune-graph", "ExecuteQuery", "", lambda r: {"graphIdentifier": find(r[1], "id"), "language": "OPEN_CYPHER",
                                                         "queryString": "MATCH (n) RETURN count(n) AS nodes"}),
        ("neptune-graph", "CreateGraphSnapshot", "",
         lambda r: {"graphIdentifier": find(r[1], "id"), "snapshotName": "docs-demo-snap"}),
        ("neptune-graph", "GetGraphSnapshot", "", lambda r: {"snapshotIdentifier": find(r[4], "id")},
         lambda p: find(p, "status") == "AVAILABLE"),
        ("neptune-graph", "DeleteGraphSnapshot", "", lambda r: {"snapshotIdentifier": find(r[4], "id")}),
        ("neptune-graph", "DeleteGraph", "", lambda r: {"graphIdentifier": find(r[1], "id"), "skipSnapshot": True}),
    ],
}

# ------------------------------------------------------------------------------------------------ route 53

DEFAULT_VPC = "vpc-00000000000000001"  # the emulator's default VPC

PAGES["route53resolver"] = {
    "model": "route53resolver", "curl": ("ListFirewallRuleGroups", {}),
    "intro": "Block a domain with DNS Firewall: a domain list, a rule group with a blocking rule, and the group "
             "associated with the emulator's default VPC. Then undo it all.",
    "steps": [
        ("route53resolver", "CreateFirewallDomainList", "",
         lambda r: {"Name": "docs-demo-blocked", "CreatorRequestId": "docs-demo-1"}),
        ("route53resolver", "UpdateFirewallDomains", "Wildcards cover every subdomain.",
         lambda r: {"FirewallDomainListId": find(r[1], "Id"), "Operation": "ADD",
                    "Domains": ["malware.example.com", "*.tracker.example.net"]}),
        ("route53resolver", "CreateFirewallRuleGroup", "",
         lambda r: {"Name": "docs-demo", "CreatorRequestId": "docs-demo-2"}),
        ("route53resolver", "CreateFirewallRule", "Queries for the listed domains get `NXDOMAIN`, as if they didn't exist.",
         lambda r: {"Name": "block-listed", "CreatorRequestId": "docs-demo-3", "FirewallRuleGroupId": find(r[3], "Id"),
                    "FirewallDomainListId": find(r[1], "Id"), "Priority": 100, "Action": "BLOCK",
                    "BlockResponse": "NXDOMAIN"}),
        ("route53resolver", "AssociateFirewallRuleGroup", "The rules now apply to every DNS query from the VPC.",
         lambda r: {"Name": "docs-demo", "CreatorRequestId": "docs-demo-4", "FirewallRuleGroupId": find(r[3], "Id"),
                    "VpcId": DEFAULT_VPC, "Priority": 101}),
        ("route53resolver", "ListFirewallRules", "", lambda r: {"FirewallRuleGroupId": find(r[3], "Id")}),
        ("route53resolver", "DisassociateFirewallRuleGroup", "",
         lambda r: {"FirewallRuleGroupAssociationId": find(r[5], "Id")}),
        ("route53resolver", "DeleteFirewallRule", "",
         lambda r: {"FirewallRuleGroupId": find(r[3], "Id"), "FirewallDomainListId": find(r[1], "Id")}),
        ("route53resolver", "DeleteFirewallRuleGroup", "", lambda r: {"FirewallRuleGroupId": find(r[3], "Id")}),
        ("route53resolver", "DeleteFirewallDomainList", "", lambda r: {"FirewallDomainListId": find(r[1], "Id")}),
    ],
}

PAGES["route53profiles"] = {
    "model": "route53profiles", "curl": ("ListProfiles", {}),
    "intro": "Create a Route 53 profile, a bundle of DNS settings to share across VPCs and accounts, associate "
             "it with the emulator's default VPC, then undo it.",
    "steps": [
        ("route53profiles", "CreateProfile", "", lambda r: {"Name": "docs-demo", "ClientToken": "docs-demo-1",
                                                           "Tags": [{"Key": "app", "Value": "docs-demo"}]}),
        ("route53profiles", "GetProfile", "", lambda r: {"ProfileId": find(r[1], "Id")}),
        ("route53profiles", "AssociateProfile", "A VPC has at most one profile.",
         lambda r: {"Name": "docs-demo-vpc", "ProfileId": find(r[1], "Id"), "ResourceId": DEFAULT_VPC}),
        ("route53profiles", "ListProfileAssociations", "", lambda r: {"ProfileId": find(r[1], "Id")}),
        ("route53profiles", "DisassociateProfile", "", lambda r: {"ProfileId": find(r[1], "Id"), "ResourceId": DEFAULT_VPC}),
        ("route53profiles", "DeleteProfile", "", lambda r: {"ProfileId": find(r[1], "Id")}),
    ],
}

PAGES["route53globalresolver"] = {
    "model": "route53globalresolver", "curl": ("ListGlobalResolvers", {}),
    "intro": "Create a global resolver, a DNS view that clients reach over DNS over HTTPS from one network, and a "
             "firewall rule that blocks a domain list in that view.",
    "steps": [
        ("route53globalresolver", "CreateGlobalResolver", "Anycast DNS resolvers in the Regions listed.",
         lambda r: {"name": "docs-demo", "regions": ["us-east-1", "eu-west-1"], "clientToken": "docs-demo-1",
                    "tags": {"app": "docs-demo"}}),
        ("route53globalresolver", "CreateDNSView", "A view holds the settings and rules for a set of clients.",
         lambda r: {"globalResolverId": find(r[1], "id"), "name": "office", "dnssecValidation": "ENABLED",
                    "clientToken": "docs-demo-2"}),
        ("route53globalresolver", "CreateAccessSource", "Clients from this network may query the view, over DoH.",
         lambda r: {"dnsViewId": find(r[2], "id"), "protocol": "DOH", "cidr": "203.0.113.0/24", "name": "office-network",
                    "clientToken": "docs-demo-3"}),
        ("route53globalresolver", "CreateFirewallDomainList", "",
         lambda r: {"globalResolverId": find(r[1], "id"), "name": "blocked", "clientToken": "docs-demo-4"}),
        ("route53globalresolver", "UpdateFirewallDomains", "",
         lambda r: {"firewallDomainListId": find(r[4], "id"), "operation": "ADD", "domains": ["malware.example.com"]}),
        ("route53globalresolver", "CreateFirewallRule", "",
         lambda r: {"dnsViewId": find(r[2], "id"), "name": "block-listed", "action": "BLOCK", "blockResponse": "NXDOMAIN",
                    "firewallDomainListId": find(r[4], "id"), "priority": 100, "clientToken": "docs-demo-5"}),
        ("route53globalresolver", "GetFirewallRule", "", lambda r: {"firewallRuleId": find(r[6], "id")}),
        ("route53globalresolver", "GetGlobalResolver", "", lambda r: {"globalResolverId": find(r[1], "id")}),
    ],
}

PAGES["route53-recovery-control-config"] = {
    "model": "route53-recovery-control-config", "title": "Route 53 Application Recovery Controller (control plane)", "curl": ("ListClusters", {}),
    "intro": "Create an Application Recovery Controller cluster, a control panel and a routing control, which "
             "is an on/off switch for traffic to one cell of an application. Then delete them.",
    "steps": [
        ("route53-recovery-control-config", "CreateCluster", "Five Regional endpoints that serve the switches.",
         lambda r: {"ClusterName": "docs-demo", "ClientToken": "docs-demo-1"}),
        ("route53-recovery-control-config", "DescribeCluster", "", lambda r: {"ClusterArn": find(r[1], "ClusterArn")},
         lambda p: find(p, "Status") == "DEPLOYED"),
        ("route53-recovery-control-config", "CreateControlPanel", "",
         lambda r: {"ClusterArn": find(r[1], "ClusterArn"), "ControlPanelName": "docs-demo", "ClientToken": "docs-demo-2"}),
        ("route53-recovery-control-config", "CreateRoutingControl", "",
         lambda r: {"ClusterArn": find(r[1], "ClusterArn"), "ControlPanelArn": find(r[3], "ControlPanelArn"),
                    "RoutingControlName": "us-east-1-cell", "ClientToken": "docs-demo-3"}),
        ("route53-recovery-control-config", "ListRoutingControls", "",
         lambda r: {"ControlPanelArn": find(r[3], "ControlPanelArn")}),
        ("route53-recovery-control-config", "DeleteRoutingControl", "",
         lambda r: {"RoutingControlArn": find(r[4], "RoutingControlArn")}),
        ("route53-recovery-control-config", "DeleteControlPanel", "",
         lambda r: {"ControlPanelArn": find(r[3], "ControlPanelArn")}),
        ("route53-recovery-control-config", "DeleteCluster", "", lambda r: {"ClusterArn": find(r[1], "ClusterArn")}),
    ],
}

PAGES["route53-recovery-cluster"] = {
    "model": "route53-recovery-cluster", "title": "Route 53 Application Recovery Controller (data plane)", "curl": ("ListRoutingControls", {}),
    "intro": "The data plane of Application Recovery Controller: create a routing control with the control plane, "
             "then turn it on and off through a cluster endpoint, as a failover would, and delete it all.",
    "steps": [
        ("route53-recovery-control-config", "CreateCluster", "", lambda r: {"ClusterName": "docs-demo", "ClientToken": "docs-demo-data-plane-1"}),
        ("route53-recovery-control-config", "DescribeCluster", "Requests to the data plane go to one of `ClusterEndpoints`.",
         lambda r: {"ClusterArn": find(r[1], "ClusterArn")}, lambda p: find(p, "Status") == "DEPLOYED"),
        ("route53-recovery-control-config", "CreateControlPanel", "",
         lambda r: {"ClusterArn": find(r[1], "ClusterArn"), "ControlPanelName": "docs-demo", "ClientToken": "docs-demo-data-plane-2"}),
        ("route53-recovery-control-config", "CreateRoutingControl", "",
         lambda r: {"ClusterArn": find(r[1], "ClusterArn"), "ControlPanelArn": find(r[3], "ControlPanelArn"),
                    "RoutingControlName": "us-east-1-cell", "ClientToken": "docs-demo-data-plane-3"}),
        ("route53-recovery-cluster", "GetRoutingControlState", "A new routing control is off.",
         lambda r: {"RoutingControlArn": find(r[4], "RoutingControlArn")}),
        ("route53-recovery-cluster", "UpdateRoutingControlState", "On: the health check tied to it reports healthy.",
         lambda r: {"RoutingControlArn": find(r[4], "RoutingControlArn"), "RoutingControlState": "On"}),
        ("route53-recovery-cluster", "ListRoutingControls", "",
         lambda r: {"ControlPanelArn": find(r[3], "ControlPanelArn")}),
        ("route53-recovery-cluster", "UpdateRoutingControlStates", "Several switches at once, as one failover.",
         lambda r: {"UpdateRoutingControlStateEntries": [
             {"RoutingControlArn": find(r[4], "RoutingControlArn"), "RoutingControlState": "Off"}]}),
        ("route53-recovery-control-config", "DeleteRoutingControl", "",
         lambda r: {"RoutingControlArn": find(r[4], "RoutingControlArn")}),
        ("route53-recovery-control-config", "DeleteControlPanel", "",
         lambda r: {"ControlPanelArn": find(r[3], "ControlPanelArn")}),
        ("route53-recovery-control-config", "DeleteCluster", "", lambda r: {"ClusterArn": find(r[1], "ClusterArn")}),
    ],
}

PAGES["route53-recovery-readiness"] = {
    "model": "route53-recovery-readiness", "title": "Route 53 Application Recovery Controller (readiness check)", "curl": ("ListRecoveryGroups", {}),
    "intro": "Readiness check is closed to new AWS accounts, and the emulator's account is a new one: creating "
             "anything is refused, as it is in AWS. Reading still works, and finds nothing.",
    "steps": [
        ("route53-recovery-readiness", "CreateCell",
         "A cell would be one independent copy of the application, such as one Region. Names allow only letters, "
         "digits and underscores.", lambda r: {"CellName": "us_east_1"}),
        ("route53-recovery-readiness", "ListCells", "", lambda r: {}),
        ("route53-recovery-readiness", "ListRecoveryGroups", "", lambda r: {}),
        ("route53-recovery-readiness", "ListRules", "The checks that readiness would run, per resource type.",
         lambda r: {"ResourceType": "AWS::DynamoDB::Table"}),
    ],
}

# ------------------------------------------------------------------------------------------------ storage and tags

ACCOUNT_ID = "000000000000"

PAGES["s3-control"] = {
    "model": "s3-control", "title": "Amazon S3 Control", "curl": ("ListAccessPoints", {"AccountId": ACCOUNT_ID}),
    "intro": "Block public access for the whole account, then create a bucket and an access point for it, look the "
             "access point up, and delete them. Every call names the account in `x-amz-account-id`.",
    "steps": [
        ("s3-control", "PutPublicAccessBlock", "Applies to every bucket of the account, whatever the bucket's own settings.",
         lambda r: {"AccountId": ACCOUNT_ID, "PublicAccessBlockConfiguration": {
             "BlockPublicAcls": True, "IgnorePublicAcls": True, "BlockPublicPolicy": True, "RestrictPublicBuckets": True}}),
        ("s3-control", "GetPublicAccessBlock", "", lambda r: {"AccountId": ACCOUNT_ID}),
        ("s3", "CreateBucket", "", lambda r: {"Bucket": "docs-demo-ap"}),
        ("s3-control", "CreateAccessPoint", "A named entry point to the bucket, with its own policy and network origin.",
         lambda r: {"AccountId": ACCOUNT_ID, "Name": "docs-demo-readers", "Bucket": "docs-demo-ap"}),
        ("s3-control", "GetAccessPoint", "", lambda r: {"AccountId": ACCOUNT_ID, "Name": "docs-demo-readers"}),
        ("s3-control", "ListAccessPoints", "", lambda r: {"AccountId": ACCOUNT_ID, "Bucket": "docs-demo-ap"}),
        ("s3-control", "DeleteAccessPoint", "", lambda r: {"AccountId": ACCOUNT_ID, "Name": "docs-demo-readers"}),
        ("s3", "DeleteBucket", "", lambda r: {"Bucket": "docs-demo-ap"}),
        ("s3-control", "DeletePublicAccessBlock", "", lambda r: {"AccountId": ACCOUNT_ID}),
    ],
}

PAGES["s3outposts"] = {
    "model": "s3outposts", "curl": ("ListEndpoints", {}),
    "intro": "Look for Outposts with S3 capacity and their endpoints. The emulator's account has no Outpost, so "
             "creating an endpoint is refused.",
    "steps": [
        ("s3outposts", "ListOutpostsWithS3", "", lambda r: {}),
        ("s3outposts", "CreateEndpoint", "An endpoint would connect a VPC to S3 on an Outpost.",
         lambda r: {"OutpostId": "op-01ac5d28a6a232904", "SubnetId": "subnet-00000000000000001",
                    "SecurityGroupId": "sg-00000000000000001"}),
        ("s3outposts", "ListEndpoints", "", lambda r: {}),
    ],
}

PAGES["s3tables"] = {
    "model": "s3tables", "curl": ("ListTableBuckets", {}),
    "intro": "Create a table bucket, a namespace and an Apache Iceberg table with a schema, find where its "
             "metadata lives, then delete them.",
    "steps": [
        ("s3tables", "CreateTableBucket", "A bucket that holds only tables.", lambda r: {"name": "docs-demo-tables"}),
        ("s3tables", "CreateNamespace", "Like a database: a group of tables.",
         lambda r: {"tableBucketARN": find(r[1], "arn"), "namespace": ["sales"]}),
        ("s3tables", "CreateTable", "",
         lambda r: {"tableBucketARN": find(r[1], "arn"), "namespace": "sales", "name": "orders", "format": "ICEBERG",
                    "metadata": {"iceberg": {"schema": {"fields": [
                        {"name": "order_id", "type": "string", "required": True},
                        {"name": "amount", "type": "decimal(10,2)"},
                        {"name": "ordered_at", "type": "timestamp"}]}}}}),
        ("s3tables", "GetTable", "", lambda r: {"tableBucketARN": find(r[1], "arn"), "namespace": "sales", "name": "orders"}),
        ("s3tables", "GetTableMetadataLocation", "Query engines such as Athena or Spark read the table from here.",
         lambda r: {"tableBucketARN": find(r[1], "arn"), "namespace": "sales", "name": "orders"}),
        ("s3tables", "ListTables", "", lambda r: {"tableBucketARN": find(r[1], "arn")}),
        ("s3tables", "DeleteTable", "", lambda r: {"tableBucketARN": find(r[1], "arn"), "namespace": "sales", "name": "orders"}),
        ("s3tables", "DeleteNamespace", "", lambda r: {"tableBucketARN": find(r[1], "arn"), "namespace": "sales"}),
        ("s3tables", "DeleteTableBucket", "", lambda r: {"tableBucketARN": find(r[1], "arn")}),
    ],
}

PAGES["s3vectors"] = {
    "model": "s3vectors", "curl": ("ListVectorBuckets", {}),
    "intro": "Create a vector bucket and a three-dimensional index, store embeddings with metadata, find the "
             "nearest ones to a query vector, then delete them.",
    "steps": [
        ("s3vectors", "CreateVectorBucket", "", lambda r: {"vectorBucketName": "docs-demo-vectors"}),
        ("s3vectors", "CreateIndex", "Real embeddings have hundreds of dimensions; three keep the page short.",
         lambda r: {"vectorBucketName": "docs-demo-vectors", "indexName": "articles", "dataType": "float32",
                    "dimension": 3, "distanceMetric": "cosine"}),
        ("s3vectors", "PutVectors", "Each vector has a key, its numbers and metadata to filter on.",
         lambda r: {"vectorBucketName": "docs-demo-vectors", "indexName": "articles", "vectors": [
             {"key": "sqs-intro", "data": {"float32": [0.9, 0.1, 0.0]}, "metadata": {"topic": "queues"}},
             {"key": "sns-intro", "data": {"float32": [0.7, 0.3, 0.1]}, "metadata": {"topic": "messaging"}},
             {"key": "s3-intro", "data": {"float32": [0.0, 0.2, 0.9]}, "metadata": {"topic": "storage"}}]}),
        ("s3vectors", "QueryVectors", "The two vectors closest to the query, with their distances.",
         lambda r: {"vectorBucketName": "docs-demo-vectors", "indexName": "articles", "topK": 2,
                    "queryVector": {"float32": [0.8, 0.2, 0.0]}, "returnDistance": True, "returnMetadata": True}),
        ("s3vectors", "GetVectors", "", lambda r: {"vectorBucketName": "docs-demo-vectors", "indexName": "articles",
                                                   "keys": ["s3-intro"], "returnData": True, "returnMetadata": True}),
        ("s3vectors", "DeleteVectors", "", lambda r: {"vectorBucketName": "docs-demo-vectors", "indexName": "articles",
                                                      "keys": ["sqs-intro", "sns-intro", "s3-intro"]}),
        ("s3vectors", "DeleteIndex", "", lambda r: {"vectorBucketName": "docs-demo-vectors", "indexName": "articles"}),
        ("s3vectors", "DeleteVectorBucket", "", lambda r: {"vectorBucketName": "docs-demo-vectors"}),
    ],
}

TAG_QUERY = json.dumps({"ResourceTypeFilters": ["AWS::AllSupported"],
                        "TagFilters": [{"Key": "app", "Values": ["docs-demo"]}]}, separators=(",", ":"))

PAGES["resource-groups"] = {
    "model": "resource-groups", "curl": ("ListGroups", {}),
    "intro": "Tag an SQS queue, create a group of every resource with that tag, list what the group holds, then "
             "delete the group and the queue.",
    "steps": [
        ("sqs", "CreateQueue", "", lambda r: {"QueueName": "docs-demo-orders", "tags": {"app": "docs-demo"}}),
        ("resource-groups", "CreateGroup", "Membership is a tag query, evaluated whenever the group is read.",
         lambda r: {"Name": "docs-demo", "Description": "Everything tagged app docs-demo",
                    "ResourceQuery": {"Type": "TAG_FILTERS_1_0", "Query": TAG_QUERY}}),
        ("resource-groups", "ListGroupResources", "", lambda r: {"Group": "docs-demo"}),
        ("resource-groups", "SearchResources", "The same query, without a group.",
         lambda r: {"ResourceQuery": {"Type": "TAG_FILTERS_1_0", "Query": TAG_QUERY}}),
        ("resource-groups", "GetGroup", "", lambda r: {"Group": "docs-demo"}),
        ("resource-groups", "DeleteGroup", "The group only; its resources stay.", lambda r: {"Group": "docs-demo"}),
        ("sqs", "DeleteQueue", "", lambda r: {"QueueUrl": find(r[1], "QueueUrl")}),
    ],
}

PAGES["resource-groups-tagging-api"] = {
    "model": "resource-groups-tagging-api", "curl": ("GetTagKeys", {}),
    "intro": "Create an SQS queue, tag it through the tagging API (which works on resources of any service), find "
             "it by its tags, then untag and delete it.",
    "steps": [
        ("sqs", "CreateQueue", "", lambda r: {"QueueName": "docs-demo-tagged"}),
        ("sqs", "GetQueueAttributes", "The tagging API names resources by ARN.",
         lambda r: {"QueueUrl": find(r[1], "QueueUrl"), "AttributeNames": ["QueueArn"]}),
        ("resource-groups-tagging-api", "TagResources", "Up to 20 resources, of any services, in one call.",
         lambda r: {"ResourceARNList": [find(r[2], "QueueArn")], "Tags": {"app": "docs-demo", "team": "payments"}}),
        ("resource-groups-tagging-api", "GetResources", "Every resource with the tag, whatever its service.",
         lambda r: {"TagFilters": [{"Key": "team", "Values": ["payments"]}]}),
        ("resource-groups-tagging-api", "GetTagValues", "", lambda r: {"Key": "team"}),
        ("resource-groups-tagging-api", "UntagResources", "",
         lambda r: {"ResourceARNList": [find(r[2], "QueueArn")], "TagKeys": ["team"]}),
        ("sqs", "DeleteQueue", "", lambda r: {"QueueUrl": find(r[1], "QueueUrl")}),
    ],
}

# ------------------------------------------------------------------------------------------------ the rest

def now_minus(minutes):
    return datetime.datetime.now(datetime.timezone.utc).replace(second=0, microsecond=0) - datetime.timedelta(minutes=minutes)


PAGES["api-gateway"] = {
    "model": "api-gateway", "title": "Amazon API Gateway (REST APIs)", "curl": ("GetRestApis", {}),
    "intro": "Build a REST API with one `GET /orders` method answered by a mock integration, deploy it to a "
             "stage, call it through the test-invoke API, then delete it.",
    "steps": [
        ("api-gateway", "CreateRestApi", "", lambda r: {"name": "docs-demo", "endpointConfiguration": {"types": ["REGIONAL"]},
                                                        "tags": {"app": "docs-demo"}}),
        ("api-gateway", "GetResources", "Every API starts with the root resource, `/`.",
         lambda r: {"restApiId": find(r[1], "id")}),
        ("api-gateway", "CreateResource", "", lambda r: {"restApiId": find(r[1], "id"), "parentId": find(r[2], "id"),
                                                         "pathPart": "orders"}),
        ("api-gateway", "PutMethod", "", lambda r: {"restApiId": find(r[1], "id"), "resourceId": find(r[3], "id"),
                                                    "httpMethod": "GET", "authorizationType": "NONE"}),
        ("api-gateway", "PutIntegration", "A mock integration: API Gateway answers by itself, from a mapping template.",
         lambda r: {"restApiId": find(r[1], "id"), "resourceId": find(r[3], "id"), "httpMethod": "GET", "type": "MOCK",
                    "requestTemplates": {"application/json": '{"statusCode": 200}'}}),
        ("api-gateway", "PutMethodResponse", "", lambda r: {"restApiId": find(r[1], "id"), "resourceId": find(r[3], "id"),
                                                            "httpMethod": "GET", "statusCode": "200"}),
        ("api-gateway", "PutIntegrationResponse", "The body the mock returns.",
         lambda r: {"restApiId": find(r[1], "id"), "resourceId": find(r[3], "id"), "httpMethod": "GET",
                    "statusCode": "200", "responseTemplates": {"application/json": '{"orders": []}'}}),
        ("api-gateway", "CreateDeployment", "A snapshot of the API, served at the `prod` stage.",
         lambda r: {"restApiId": find(r[1], "id"), "stageName": "prod"}),
        ("api-gateway", "TestInvokeMethod", "Runs the method without an HTTP call to the stage.",
         lambda r: {"restApiId": find(r[1], "id"), "resourceId": find(r[3], "id"), "httpMethod": "GET"}),
        ("api-gateway", "DeleteRestApi", "", lambda r: {"restApiId": find(r[1], "id")}),
    ],
}

PAGES["apigatewaymanagementapi"] = {
    "model": "apigatewaymanagementapi", "title": "Amazon API Gateway Management API (WebSocket connections)", "curl": ("GetConnection", {"ConnectionId": "L0SM9cOFvHcCIhw="}),
    "base_path": {"apigatewaymanagementapi": "/prod"},
    "intro": "The API a backend calls to push messages to the clients of a WebSocket API. Its endpoint is the "
             "stage's URL, so every path starts with the stage, `/prod`. Create a WebSocket API and its stage with "
             "API Gateway V2, then talk to a connection id. No client is connected, so the connection is reported "
             "gone, which is what a backend sees after a client disconnects.",
    "steps": [
        ("apigatewayv2", "CreateApi", "Routes are chosen by the `action` field of each message.",
         lambda r: {"Name": "docs-demo-chat", "ProtocolType": "WEBSOCKET", "RouteSelectionExpression": "$request.body.action"}),
        ("apigatewayv2", "CreateStage", "", lambda r: {"ApiId": find(r[1], "apiId"), "StageName": "prod", "AutoDeploy": True}),
        ("apigatewaymanagementapi", "PostToConnection", "The message is the body, as is.",
         lambda r: {"ConnectionId": "L0SM9cOFvHcCIhw=", "Data": b'{"message":"hello"}'}),
        ("apigatewaymanagementapi", "GetConnection", "", lambda r: {"ConnectionId": "L0SM9cOFvHcCIhw="}),
        ("apigatewaymanagementapi", "DeleteConnection", "", lambda r: {"ConnectionId": "L0SM9cOFvHcCIhw="}),
        ("apigatewayv2", "DeleteApi", "", lambda r: {"ApiId": find(r[1], "apiId")}),
    ],
}

PAGES["cloudwatch"] = {
    "model": "cloudwatch", "curl": ("ListMetrics", {"Namespace": "AWS/SQS"}),
    "intro": "Publish a custom metric, read it back, create an alarm on it, force the alarm's state to see its "
             "history, then delete the alarm.",
    "steps": [
        ("cloudwatch", "PutMetricData", "A metric exists once it has a data point; no create call is needed.",
         lambda r: {"Namespace": "DocsDemo", "MetricData": [
             {"MetricName": "Orders", "Dimensions": [{"Name": "Service", "Value": "checkout"}], "Value": 3, "Unit": "Count"},
             {"MetricName": "Orders", "Dimensions": [{"Name": "Service", "Value": "checkout"}], "Value": 5, "Unit": "Count"}]}),
        ("cloudwatch", "ListMetrics", "", lambda r: {"Namespace": "DocsDemo"}),
        ("cloudwatch", "GetMetricData", "The sum per 5 minutes over the last hour.",
         lambda r: {"StartTime": now_minus(60), "EndTime": now_minus(-5), "MetricDataQueries": [
             {"Id": "orders", "MetricStat": {"Metric": {"Namespace": "DocsDemo", "MetricName": "Orders",
                                                       "Dimensions": [{"Name": "Service", "Value": "checkout"}]},
                                             "Period": 300, "Stat": "Sum"}}]}),
        ("cloudwatch", "PutMetricAlarm", "In alarm when more than 100 orders arrive in 5 minutes.",
         lambda r: {"AlarmName": "docs-demo-order-spike", "Namespace": "DocsDemo", "MetricName": "Orders",
                    "Dimensions": [{"Name": "Service", "Value": "checkout"}], "Statistic": "Sum", "Period": 300,
                    "EvaluationPeriods": 1, "Threshold": 100, "ComparisonOperator": "GreaterThanThreshold",
                    "TreatMissingData": "notBreaching"}),
        ("cloudwatch", "SetAlarmState", "For testing actions: the next evaluation sets the real state again.",
         lambda r: {"AlarmName": "docs-demo-order-spike", "StateValue": "ALARM", "StateReason": "docs demo"}),
        ("cloudwatch", "DescribeAlarms", "", lambda r: {"AlarmNames": ["docs-demo-order-spike"]}),
        ("cloudwatch", "DescribeAlarmHistory", "", lambda r: {"AlarmName": "docs-demo-order-spike", "HistoryItemType": "StateUpdate"}),
        ("cloudwatch", "DeleteAlarms", "", lambda r: {"AlarmNames": ["docs-demo-order-spike"]}),
    ],
}

ORDER_PATTERN = json.dumps({"source": ["docs.demo.orders"], "detail-type": ["OrderPlaced"]}, separators=(",", ":"))


def demo_event(detail_type):
    return json.dumps({"id": "1", "account": "000000000000", "source": "docs.demo.orders", "time": "2026-01-01T00:00:00Z",
                       "region": "us-east-1", "resources": [], "detail-type": detail_type,
                       "detail": {"orderId": "o-42", "amount": 19.99}}, separators=(",", ":"))

PAGES["cloudwatch-events"] = {
    "model": "cloudwatch-events", "title": "Amazon EventBridge (CloudWatch Events)", "curl": ("ListEventBuses", {}),
    "intro": "Create an event bus and a rule that sends matching events to an SQS queue, publish an event, and "
             "test the rule's pattern against events. The emulator accepts the event but doesn't deliver it to the "
             "queue. Then delete it all.",
    "steps": [
        ("cloudwatch-events", "CreateEventBus", "", lambda r: {"Name": "docs-demo"}),
        ("sqs", "CreateQueue", "", lambda r: {"QueueName": "docs-demo-events"}),
        ("sqs", "GetQueueAttributes", "", lambda r: {"QueueUrl": find(r[2], "QueueUrl"), "AttributeNames": ["QueueArn"]}),
        ("cloudwatch-events", "PutRule", "Matches on the fields of the event, here its source and type.",
         lambda r: {"Name": "order-placed", "EventBusName": "docs-demo", "EventPattern": ORDER_PATTERN}),
        ("cloudwatch-events", "PutTargets", "",
         lambda r: {"Rule": "order-placed", "EventBusName": "docs-demo",
                    "Targets": [{"Id": "queue", "Arn": find(r[3], "QueueArn")}]}),
        ("cloudwatch-events", "PutEvents", "`Detail` is a JSON object, sent as a string.",
         lambda r: {"Entries": [{"EventBusName": "docs-demo", "Source": "docs.demo.orders", "DetailType": "OrderPlaced",
                                 "Detail": json.dumps({"orderId": "o-42", "amount": 19.99}, separators=(",", ":"))}]}),
        ("cloudwatch-events", "TestEventPattern", "Checks a pattern against an event, without sending anything: "
         "this is the event above, as the rule sees it.",
         lambda r: {"EventPattern": ORDER_PATTERN, "Event": demo_event("OrderPlaced")}),
        ("cloudwatch-events", "TestEventPattern", "Another type of event from the same source doesn't match.",
         lambda r: {"EventPattern": ORDER_PATTERN, "Event": demo_event("OrderShipped")}),
        ("cloudwatch-events", "RemoveTargets", "", lambda r: {"Rule": "order-placed", "EventBusName": "docs-demo", "Ids": ["queue"]}),
        ("cloudwatch-events", "DeleteRule", "", lambda r: {"Name": "order-placed", "EventBusName": "docs-demo"}),
        ("cloudwatch-events", "DeleteEventBus", "", lambda r: {"Name": "docs-demo"}),
        ("sqs", "DeleteQueue", "", lambda r: {"QueueUrl": find(r[2], "QueueUrl")}),
    ],
}

DEMO_SSH_KEY = ("ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIGRvY3MtZGVtby1rZXktbm90LWEtcmVhbC1vbmUtMDAwMDAwMDA "
                "docs-demo")

PAGES["ec2-instance-connect"] = {
    "model": "ec2-instance-connect", "curl": ("SendSSHPublicKey", {
        "InstanceId": "i-00000000000000001", "InstanceOSUser": "ec2-user", "SSHPublicKey": DEMO_SSH_KEY}),
    "intro": "Push a public key to an instance for 60 seconds, so an SSH client holding the private key can log "
             "in. There is no instance with this id, so the call names that error, the one an SDK has to handle.",
    "steps": [
        ("ec2-instance-connect", "SendSSHPublicKey", "",
         lambda r: {"InstanceId": "i-00000000000000001", "InstanceOSUser": "ec2-user", "SSHPublicKey": DEMO_SSH_KEY}),
        ("ec2-instance-connect", "SendSerialConsoleSSHPublicKey", "The same, for the instance's serial console.",
         lambda r: {"InstanceId": "i-00000000000000001", "SSHPublicKey": DEMO_SSH_KEY}),
    ],
}

PAGES["elastic-beanstalk"] = {
    "model": "elastic-beanstalk", "curl": ("DescribeApplications", {}),
    "intro": "Create an application and an environment on a platform the service lists, look at the "
             "environment's events, then terminate it and delete the application.",
    "steps": [
        ("elastic-beanstalk", "CreateApplication", "", lambda r: {"ApplicationName": "docs-demo", "Description": "docs demo"}),
        ("elastic-beanstalk", "ListAvailableSolutionStacks", "The platforms an environment can run on.", lambda r: {}),
        ("elastic-beanstalk", "CreateEnvironment", "Without a version, the environment runs the platform's sample application.",
         lambda r: {"ApplicationName": "docs-demo", "EnvironmentName": "docs-demo-prod",
                    "SolutionStackName": next(s for s in find(find(r[2], "SolutionStacks"), "member") if "Python" in s),
                    "Tags": [{"Key": "app", "Value": "docs-demo"}]}),
        ("elastic-beanstalk", "DescribeEnvironments", "", lambda r: {"EnvironmentNames": ["docs-demo-prod"]}),
        ("elastic-beanstalk", "DescribeEvents", "", lambda r: {"ApplicationName": "docs-demo", "MaxRecords": 5}),
        ("elastic-beanstalk", "TerminateEnvironment", "", lambda r: {"EnvironmentName": "docs-demo-prod"}),
        ("elastic-beanstalk", "DeleteApplication", "", lambda r: {"ApplicationName": "docs-demo", "TerminateEnvByForce": True}),
    ],
}

PAGES["kafkaconnect"] = {
    "model": "kafkaconnect", "title": "Amazon MSK Connect", "curl": ("ListConnectors", {}),
    "intro": "Upload a connector plugin to S3 and register it, create a worker configuration and a connector that "
             "reads from a Kafka cluster, then delete them.",
    "steps": [
        ("iam", "CreateRole", "The connector runs with this role.",
         lambda r: {"RoleName": "docs-demo-connect", "AssumeRolePolicyDocument": assume_role_policy("kafkaconnect.amazonaws.com")}),
        ("s3", "CreateBucket", "", lambda r: {"Bucket": "docs-demo-plugins"}),
        ("s3", "PutObject", "The plugin's jars, zipped. This text stands in for them.",
         lambda r: {"Bucket": "docs-demo-plugins", "Key": "s3-sink.zip", "Body": b"stand-in for the plugin's zip"}),
        ("kafkaconnect", "CreateCustomPlugin", "",
         lambda r: {"name": "docs-demo-s3-sink", "contentType": "ZIP", "location": {"s3Location": {
             "bucketArn": "arn:aws:s3:::docs-demo-plugins", "fileKey": "s3-sink.zip"}}}),
        ("kafkaconnect", "CreateWorkerConfiguration", "Kafka Connect worker properties, base64-encoded.",
         lambda r: {"name": "docs-demo", "propertiesFileContent": base64.b64encode(
             b"key.converter=org.apache.kafka.connect.storage.StringConverter\n"
             b"value.converter=org.apache.kafka.connect.storage.StringConverter\n").decode()}),
        ("kafkaconnect", "DescribeCustomPlugin", "", lambda r: {"customPluginArn": find(r[4], "customPluginArn")},
         lambda p: find(p, "customPluginState") == "ACTIVE"),
        ("kafkaconnect", "CreateConnector", "One worker, reading the `orders` topic.",
         lambda r: {"connectorName": "docs-demo-orders-sink", "kafkaConnectVersion": "2.7.1",
                    "capacity": {"provisionedCapacity": {"mcuCount": 1, "workerCount": 1}},
                    "connectorConfiguration": {"connector.class": "io.confluent.connect.s3.S3SinkConnector",
                                               "tasks.max": "1", "topics": "orders"},
                    "kafkaCluster": {"apacheKafkaCluster": {"bootstrapServers": "b-1.docs-demo.kafka.us-east-1.amazonaws.com:9098",
                                                            "vpc": {"subnets": ["subnet-00000000000000001"],
                                                                    "securityGroups": ["sg-00000000000000001"]}}},
                    "kafkaClusterClientAuthentication": {"authenticationType": "NONE"},
                    "kafkaClusterEncryptionInTransit": {"encryptionType": "PLAINTEXT"},
                    "plugins": [{"customPlugin": {"customPluginArn": find(r[4], "customPluginArn"), "revision": 1}}],
                    "workerConfiguration": {"workerConfigurationArn": find(r[5], "workerConfigurationArn"), "revision": 1},
                    "serviceExecutionRoleArn": find(r[1], "Arn")}),
        ("kafkaconnect", "DescribeConnector", "", lambda r: {"connectorArn": find(r[7], "connectorArn")}),
        ("kafkaconnect", "DeleteConnector", "", lambda r: {"connectorArn": find(r[7], "connectorArn")}),
        ("kafkaconnect", "DeleteWorkerConfiguration", "", lambda r: {"workerConfigurationArn": find(r[5], "workerConfigurationArn")}),
        ("kafkaconnect", "DeleteCustomPlugin", "", lambda r: {"customPluginArn": find(r[4], "customPluginArn")}),
        ("s3", "DeleteObject", "", lambda r: {"Bucket": "docs-demo-plugins", "Key": "s3-sink.zip"}),
        ("s3", "DeleteBucket", "", lambda r: {"Bucket": "docs-demo-plugins"}),
        ("iam", "DeleteRole", "", lambda r: {"RoleName": "docs-demo-connect"}),
    ],
}

AURORA_ARN = "arn:aws:rds:us-east-1:000000000000:cluster:docs-demo-data-api"

PAGES["rds-data"] = {
    "model": "rds-data", "title": "Amazon RDS Data API", "curl": ("ExecuteStatement", {"resourceArn": AURORA_ARN, "secretArn": "arn:aws:secretsmanager:us-east-1:000000000000:secret:example", "sql": "SELECT 1"}),
    "intro": "Run SQL over HTTPS with the Data API: create an Aurora PostgreSQL cluster with the HTTP endpoint on "
             "and a secret with its credentials, then create a table, insert rows in a transaction and query them.",
    "steps": [
        ("rds", "CreateDBCluster", "`EnableHttpEndpoint` turns the Data API on.",
         lambda r: {"DBClusterIdentifier": "docs-demo-data-api", "Engine": "aurora-postgresql", "MasterUsername": "docsadmin",
                    "MasterUserPassword": rc.DEMO_PASSWORD, "EnableHttpEndpoint": True, "DatabaseName": "shop"}),
        ("rds", "CreateDBInstance", "Statements run on the cluster's writer instance.",
         lambda r: {"DBInstanceIdentifier": "docs-demo-data-api-1", "DBInstanceClass": "db.r6g.large",
                    "Engine": "aurora-postgresql", "DBClusterIdentifier": "docs-demo-data-api"}),
        ("secrets-manager", "CreateSecret", "The Data API signs in with the credentials in this secret. The SDKs "
         "fill in `ClientRequestToken` themselves.",
         lambda r: {"Name": "docs-demo-data-api", "ClientRequestToken": "00000000-0000-4000-8000-00000000d0c5",
                    "SecretString": json.dumps(
             {"username": "docsadmin", "password": rc.DEMO_PASSWORD}, separators=(",", ":"))}),
        ("rds-data", "ExecuteStatement", "",
         lambda r: {"resourceArn": AURORA_ARN, "secretArn": find(r[3], "ARN"), "database": "shop",
                    "sql": "CREATE TABLE orders (id text PRIMARY KEY, amount numeric(10,2))"}),
        ("rds-data", "BeginTransaction", "", lambda r: {"resourceArn": AURORA_ARN, "secretArn": find(r[3], "ARN"), "database": "shop"}),
        ("rds-data", "BatchExecuteStatement", "One statement, run once per parameter set.",
         lambda r: {"resourceArn": AURORA_ARN, "secretArn": find(r[3], "ARN"), "database": "shop",
                    "transactionId": find(r[5], "transactionId"),
                    "sql": "INSERT INTO orders (id, amount) VALUES (:id, :amount::numeric)",
                    "parameterSets": [[{"name": "id", "value": {"stringValue": "o-41"}},
                                       {"name": "amount", "value": {"stringValue": "12.50"}}],
                                      [{"name": "id", "value": {"stringValue": "o-42"}},
                                       {"name": "amount", "value": {"stringValue": "19.99"}}]]}),
        ("rds-data", "CommitTransaction", "", lambda r: {"resourceArn": AURORA_ARN, "secretArn": find(r[3], "ARN"),
                                                         "transactionId": find(r[5], "transactionId")}),
        ("rds-data", "ExecuteStatement", "`formatRecordsAs` returns the rows as one JSON string.",
         lambda r: {"resourceArn": AURORA_ARN, "secretArn": find(r[3], "ARN"), "database": "shop",
                    "sql": "SELECT id, amount FROM orders WHERE amount > :min ORDER BY id",
                    "parameters": [{"name": "min", "value": {"doubleValue": 10}}], "formatRecordsAs": "JSON"}),
        ("secrets-manager", "DeleteSecret", "", lambda r: {"SecretId": "docs-demo-data-api", "ForceDeleteWithoutRecovery": True}),
        ("rds", "DeleteDBInstance", "", lambda r: {"DBInstanceIdentifier": "docs-demo-data-api-1", "SkipFinalSnapshot": True}),
        ("rds", "DeleteDBCluster", "", lambda r: {"DBClusterIdentifier": "docs-demo-data-api", "SkipFinalSnapshot": True}),
    ],
}

WAF_IP = {"Type": "IPV4", "Value": "192.0.2.44/32"}

PAGES["waf"] = {
    "model": "waf", "title": "AWS WAF Classic", "curl": ("ListIPSets", {}),
    "intro": "AWS WAF Classic, the first version of WAF: every change takes a change token. Create an IP set, add "
             "an address, check that the change went through, then empty and delete the set. The emulator "
             "implements only IP sets of WAF Classic; use WAFV2 for new work.",
    "steps": [
        ("waf", "GetChangeToken", "A token for one change; WAF Classic refuses a change without a fresh one.", lambda r: {}),
        ("waf", "CreateIPSet", "", lambda r: {"Name": "docs-demo-blocked", "ChangeToken": find(r[1], "ChangeToken")}),
        ("waf", "GetChangeToken", "", lambda r: {}),
        ("waf", "UpdateIPSet", "", lambda r: {"IPSetId": find(r[2], "IPSetId"), "ChangeToken": find(r[3], "ChangeToken"),
                                              "Updates": [{"Action": "INSERT", "IPSetDescriptor": WAF_IP}]}),
        ("waf", "GetChangeTokenStatus", "`INSYNC` once the change has reached every edge location.",
         lambda r: {"ChangeToken": find(r[3], "ChangeToken")}),
        ("waf", "GetIPSet", "", lambda r: {"IPSetId": find(r[2], "IPSetId")}),
        ("waf", "GetChangeToken", "", lambda r: {}),
        ("waf", "UpdateIPSet", "A set must be empty before it can be deleted.",
         lambda r: {"IPSetId": find(r[2], "IPSetId"), "ChangeToken": find(r[7], "ChangeToken"),
                    "Updates": [{"Action": "DELETE", "IPSetDescriptor": WAF_IP}]}),
        ("waf", "GetChangeToken", "", lambda r: {}),
        ("waf", "DeleteIPSet", "", lambda r: {"IPSetId": find(r[2], "IPSetId"), "ChangeToken": find(r[9], "ChangeToken")}),
    ],
}

PAGES["waf-regional"] = {
    "model": "waf-regional", "title": "AWS WAF Classic Regional", "curl": ("ListWebACLs", {}),
    "intro": "AWS WAF Classic for Regional resources such as load balancers: create an IP set and a rule that "
             "matches it; every change takes a change token. A new web ACL is refused, as in AWS: WAF Classic no "
             "longer accepts them. Then remove the rule and the set.",
    "steps": [
        ("waf-regional", "GetChangeToken", "", lambda r: {}),
        ("waf-regional", "CreateIPSet", "", lambda r: {"Name": "docs-demo-blocked", "ChangeToken": find(r[1], "ChangeToken")}),
        ("waf-regional", "GetChangeToken", "", lambda r: {}),
        ("waf-regional", "UpdateIPSet", "", lambda r: {"IPSetId": find(r[2], "IPSetId"), "ChangeToken": find(r[3], "ChangeToken"),
                                                       "Updates": [{"Action": "INSERT", "IPSetDescriptor": WAF_IP}]}),
        ("waf-regional", "GetChangeToken", "", lambda r: {}),
        ("waf-regional", "CreateRule", "", lambda r: {"Name": "docs-demo-block-ips", "MetricName": "DocsDemoBlockIps",
                                                      "ChangeToken": find(r[5], "ChangeToken")}),
        ("waf-regional", "GetChangeToken", "", lambda r: {}),
        ("waf-regional", "UpdateRule", "The rule matches requests from the IP set.",
         lambda r: {"RuleId": find(r[6], "RuleId"), "ChangeToken": find(r[7], "ChangeToken"), "Updates": [
             {"Action": "INSERT", "Predicate": {"Negated": False, "Type": "IPMatch", "DataId": find(r[2], "IPSetId")}}]}),
        ("waf-regional", "GetChangeToken", "", lambda r: {}),
        ("waf-regional", "CreateWebACL", "Refused: new web ACLs have to be created in WAFV2.",
         lambda r: {"Name": "docs-demo", "MetricName": "DocsDemo", "DefaultAction": {"Type": "ALLOW"},
                    "ChangeToken": find(r[9], "ChangeToken")}),
        ("waf-regional", "GetRule", "", lambda r: {"RuleId": find(r[6], "RuleId")}),
        ("waf-regional", "GetChangeToken", "", lambda r: {}),
        ("waf-regional", "UpdateRule", "", lambda r: {"RuleId": find(r[6], "RuleId"), "ChangeToken": find(r[12], "ChangeToken"), "Updates": [
            {"Action": "DELETE", "Predicate": {"Negated": False, "Type": "IPMatch", "DataId": find(r[2], "IPSetId")}}]}),
        ("waf-regional", "GetChangeToken", "", lambda r: {}),
        ("waf-regional", "DeleteRule", "", lambda r: {"RuleId": find(r[6], "RuleId"), "ChangeToken": find(r[14], "ChangeToken")}),
        ("waf-regional", "GetChangeToken", "", lambda r: {}),
        ("waf-regional", "UpdateIPSet", "", lambda r: {"IPSetId": find(r[2], "IPSetId"), "ChangeToken": find(r[16], "ChangeToken"),
                                                       "Updates": [{"Action": "DELETE", "IPSetDescriptor": WAF_IP}]}),
        ("waf-regional", "GetChangeToken", "", lambda r: {}),
        ("waf-regional", "DeleteIPSet", "", lambda r: {"IPSetId": find(r[2], "IPSetId"), "ChangeToken": find(r[18], "ChangeToken")}),
    ],
}

LOG_T0 = 0  # set at start: now, in milliseconds
BEDROCK_MODEL = "amazon.nova-micro-v1:0"


# ------------------------------------------------------------------------------------------------ page

def slug(heading):
    return re.sub(r"[^a-z0-9 -]", "", heading.lower()).replace(" ", "-")


def run_walkthrough(sess, models, spec, verbose=False):
    results, parsed_by_step = [], {}
    for i, (mk, op, note, build, *until) in enumerate(spec["steps"], 1):
        m = models[mk]
        value = build(parsed_by_step)
        # A resource that is still being created answers with an error, or (with `until`) without the
        # field a later step needs: try again for up to 30 seconds, as recapture-emulator-docs.py does.
        for _ in range(60):
            x = sess.call(m, op, value)
            ok = 200 <= x["resp"]["status"] < 300 and (not until or until[0](parsed(x)))
            if ok: break
            time.sleep(0.5)
        parsed_by_step[i] = parsed(x)
        results.append((i, mk, op, note, x))
        if verbose:
            r = x["resp"]
            print(f"  {i}. {mk} {op}: {r['status']} {rc.error_code(r) or ''} {r['body'][:300]!r}")
    return results


def build_page(name, version, verbose=False):
    spec = PAGES[name]
    models = {}
    for mk in [s[0] for s in spec["steps"]] + [spec["model"]]:
        if mk not in models: models[mk] = Model(mk)
    for mk, base in spec.get("base_path", {}).items(): models[mk].base_path = base
    main = models[spec["model"]]
    sess = Session()
    walk = run_walkthrough(sess, models, spec, verbose)
    if verbose: return None

    known = rc.previous_categories(rc.PAGES)
    today = datetime.date.today().isoformat()
    out = [f"# {spec.get('title', main.title)}", "", "## Wire protocol", "",
           f"- **Protocol:** `{main.protocol}`", f"- **SDK id:** `{main.sdk_id}`",
           f"- **sigv4 signing name:** `{main.signing}`", f"- **Endpoint prefix:** `{main.endpoint_prefix}`",
           f"- **ARN namespace:** `{main.arn_namespace}`", "", "## Calling the emulator", "",
           f"Every request and response on this page was sent to and returned by a running AWS Emulator at "
           f"`https://127.0.0.1:9297` on {today} (emulator {version}). Requests are signed with SigV4 for Region "
           f"`us-east-1` and signing name `{main.signing}`, using the credentials the emulator writes to "
           f"`~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. "
           f"The access key, signatures and any secrets the emulator returned are replaced with placeholders such as "
           f"`<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in "
           f"order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.", ""]
    curl_op, curl_in = spec["curl"]
    method, target, headers, body = serialize(main, curl_op, curl_in)
    out += [f"The AWS CLI and SDKs need nothing more than the environment variables from the "
            f"[Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests "
            f"itself, this is `{curl_op}`:", "", "```sh",
            "KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)",
            "SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)",
            f'curl -sS --aws-sigv4 "aws:amz:us-east-1:{main.signing}" --user "$KEY:$SECRET" \\',
            "  --cacert ~/.aws/emulator/9297/ca.pem \\"]
    if method != "GET": out.append(f"  -X {method} \\")
    for k, v in headers: out.append(f"  -H '{k}: {v}' \\")
    if body or method == "POST": out.append(f"  --data-binary '{body.decode() or '{}'}' \\")
    out += [f"  'https://127.0.0.1:9297{target}'", "```", "", "## End-to-end walkthrough", "",
            spec["intro"] + " Each step is one real call; values such as ids and ARNs come from the responses of "
                            "earlier steps.", ""]
    anchors = {}
    for i, mk, op, note, x in walk:
        heading = f"{i}. {op}" if mk == spec["model"] else f"{i}. {models[mk].title}: {op}"
        if mk == spec["model"]: anchors.setdefault(op, slug(heading))
        req, resp = sess.render(x, 60)
        out += [f"### {heading}", ""] + ([note, ""] if note else []) + \
               ["**Request**", "", "```http", req, "```", "", "**Response**", "", "```http", resp, "```", ""]

    refs = [(op, sess.call(main, op, placeholder(main, main.input_of(op)))) for op in sorted(main.ops)]
    accepted = sum(1 for _, x in refs if 200 <= x["resp"]["status"] < 300)
    nyi = sum(1 for _, x in refs if x["resp"]["status"] == 501)
    out += ["## Operations", "",
            "Every operation of the model, each called once with placeholder values for its required members only "
            "(`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely "
            "names a real resource, so most answers are the operation's validation or not-found error; that is still "
            "the exact response shape a client has to handle. Every request and response shows all of its headers, "
            "as in the walkthrough.", "",
            f"Of {len(refs)} operations, {accepted} accepted the placeholder call, {nyi} answer `501 NotImplemented`, "
            f"and the rest refused it with a modelled error.", ""]
    for op, x in refs:
        req, resp = sess.render(x, 20)
        line = rc.explanation(x["resp"], known)
        if not 200 <= x["resp"]["status"] < 300 and x["resp"]["status"] != 501 and op in anchors:
            line += f" See [the walkthrough](#{anchors[op]}) for a successful call."
        out += [f"### {op}", "", main.doc(op), "", "```http", req, "```", "", "```http", resp, "```", "", line, ""]
    return "\n".join(out).rstrip("\n") + "\n"


def main():
    global LOG_T0
    ap = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    ap.add_argument("pages", nargs="+", choices=sorted(PAGES))
    ap.add_argument("--emulator-version")
    ap.add_argument("--walkthrough-only", action="store_true", help="run the walkthroughs and print the answers")
    args = ap.parse_args()
    if not args.walkthrough_only and not args.emulator_version: ap.error("--emulator-version is required to write pages")
    rc.load_credentials()
    LOG_T0 = int(time.time() * 1000) - 60_000
    for name in args.pages:
        if args.walkthrough_only:
            print(name)
            build_page(name, None, verbose=True)
        else:
            path = rc.PAGES / f"{name}.md"
            path.write_text(build_page(name, args.emulator_version))
            print(f"wrote {path.relative_to(ROOT)}")


if __name__ == "__main__":
    sys.exit(main())
