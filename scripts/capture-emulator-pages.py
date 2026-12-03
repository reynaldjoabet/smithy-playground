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
MODELS = ROOT / "src" / "main" / "resources" / "models"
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
    target = path + ("?" + fixed_query if fixed_query else "")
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
        rb = rc.truncate(rc.redact_text(rc.pretty(x["body"], x["ct"]), self.st), limit)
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


def distribution_config(ref, enabled=True, etc=None):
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
            ("cloudfront", "UpdateDistribution", "The whole config again, with `Enabled` false.",
             lambda r: {"Id": find(r[1], "Id"), "IfMatch": r[4]["__headers"].get("etag"),
                        "DistributionConfig": distribution_config("docs-demo-1", enabled=False)}),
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
    main = models[spec["model"]]
    sess = Session()
    walk = run_walkthrough(sess, models, spec, verbose)
    if verbose: return None

    known = rc.previous_categories(rc.PAGES)
    today = datetime.date.today().isoformat()
    out = [f"# {main.title}", "", "## Wire protocol", "",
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
