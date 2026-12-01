# HTTP on the wire: how a message is encoded, and how a server takes it apart

When two machines communicate over a network, establishing a transport connection (such as a TCP handshake) is only the first step. While TCP ensures reliable, in-order delivery of raw bytes, it has no intrinsic understanding of what those bytes mean. For meaningful communication, both the client and server must agree upon an application protocol—a shared language and grammar that dictates how commands, data, and responses are formatted, delimited, and parsed.

This page shows that grammar for HTTP, byte by byte, from real exchanges: how a request and a response are laid out, how the receiver finds where the body ends, how the body itself is encoded, and the steps a server takes to turn the bytes back into a request it can act on. [HTTP, data formats and protocols](http-and-formats.md) explains what each part *means*; [Wire protocols](wire-protocols.md) sets HTTP beside PostgreSQL, Redis, MongoDB, Kafka and SSH.

## How these were captured

Every exchange below was sent on 2026-11-30 by curl 8.7.1 to a small Node.js v26.13.0 server (Node's built-in `http` and `http2` modules), through a TCP proxy that recorded the bytes in both directions. The server also logged how Node's parser took each request apart.

In the listings, each `\r\n` is the two bytes carriage return and line feed (`0D 0A`) that end a line in HTTP, written out so they're visible. A line feed inside a body, which is data and not HTTP framing, is shown as `\x0a`.

## The shape of an HTTP/1.1 message

Every HTTP/1.1 message, request or response, has the same four parts ([RFC 9112](https://www.rfc-editor.org/rfc/rfc9112), section 2.1):

```text
HTTP-message = start-line CRLF
               *( field-line CRLF )
               CRLF
               [ message-body ]

request-line = method SP request-target SP HTTP-version
status-line  = HTTP-version SP status-code SP [ reason-phrase ]
field-line   = field-name ":" OWS field-value OWS
```

- **A start line:** the request line (`GET /forecasts/Oslo HTTP/1.1`) or the status line (`HTTP/1.1 200 OK`). The three parts are separated by single spaces (`SP`).
- **Header fields:** one per line, `Name: value`. `OWS` is optional whitespace around the value.
- **An empty line:** `\r\n` on its own. This is how the receiver knows the headers have ended.
- **An optional body:** bytes, as many as the headers say. Nothing in the body itself marks its end.

Everything up to the empty line is text in a restricted character set, so a parser can read it line by line. The body is opaque bytes, which is why its length has to be stated in advance.

### Structure of an HTTP Request

An HTTP request consists of four distinct segments:
- **The Request Line:** Defines the HTTP verb, the target URI, and the protocol version.
- **Headers:** Key-value pairs containing metadata about the request, connection, or client.
- **Message Delimiter:** A mandatory empty line (`\r\n`) indicating the end of the headers.
- **Optional Message Body:** Raw payload data (JSON, form data, binary, etc.).

### Why `\r\n` (CRLF)?

The HTTP specification mandates Carriage Return (`\r`, ASCII 13) followed by Line Feed (`\n`, ASCII 10), often abbreviated as CRLF, as the standard line terminator.

The pair comes from teleprinters: carriage return moved the print head back to the start of the line, and line feed advanced the paper. Telnet's "network virtual terminal" made CRLF the standard end of line on the network, and the text protocols built on it, FTP, SMTP and then HTTP, kept it. Operating systems still disagree on line endings (Unix uses `\n`, Windows `\r\n`, classic Mac OS used `\r`), so fixing one convention on the wire means every platform sends and reads the same bytes, whatever it uses in its own files.

RFC 9112 is strict about what senders write and lenient about what recipients accept: a sender must use CRLF, but a recipient may treat a bare `\n` as a line ending and ignore a preceding `\r`. That leniency is exactly the kind of difference that [SMTP smuggling](wire-protocols.md#versioning-inspection-and-failure-modes) exploited: two servers that disagree on whether a bare `\n` ends a line disagree on where a message ends.

## A GET, byte by byte

Capture 01: `curl "http://127.0.0.1:8080/forecasts/Oslo?units=METRIC"`.

```text
GET /forecasts/Oslo?units=METRIC HTTP/1.1\r\n
Host: 127.0.0.1:8080\r\n
User-Agent: curl/8.7.1\r\n
Accept: */*\r\n
\r\n
```

104 bytes, and all of them are the header block: a `GET` has no body, so the request ends at the empty line.

```text
HTTP/1.1 200 OK\r\n
Content-Type: application/json\r\n
Date: Mon, 30 Nov 2026 20:10:20 GMT\r\n
Connection: keep-alive\r\n
Keep-Alive: timeout=5\r\n
Content-Length: 41\r\n
\r\n
{"city":"Oslo","units":"METRIC","high":4}
```

| Part | Bytes | Meaning |
|---|---|---|
| `GET` | method | Read the resource; no body follows. |
| `/forecasts/Oslo?units=METRIC` | request target | The path `/forecasts/Oslo`, and after `?` the query `units=METRIC`. Both are percent-encoded text. |
| `HTTP/1.1` | version | The grammar the rest of the message follows. |
| `Host: 127.0.0.1:8080` | header | Which server is meant; required in HTTP/1.1, because one IP address can serve many sites. |
| `Accept: */*` | header | Which response media types the client takes: here, any. |
| `200 OK` | status | Success. `OK` is the reason phrase, for people; parsers ignore it. |
| `Content-Type: application/json` | header | How to read the body. |
| `Connection: keep-alive`, `Keep-Alive: timeout=5` | headers | The server will keep the TCP connection open for 5 seconds of idleness, so the next request can reuse it. |
| `Content-Length: 41` | header | The body is exactly 41 bytes. |

At the byte level, the `POST` in capture 02 shows the line endings and the empty line that separates the headers from the body:

```text
00000000: 50 4f 53 54 20 2f 66 6f 72 65 63 61 73 74 73 20  POST /forecasts
00000010: 48 54 54 50 2f 31 2e 31 0d 0a 48 6f 73 74 3a 20  HTTP/1.1..Host:
00000020: 31 32 37 2e 30 2e 30 2e 31 3a 38 30 38 30 0d 0a  127.0.0.1:8080..
00000030: 55 73 65 72 2d 41 67 65 6e 74 3a 20 63 75 72 6c  User-Agent: curl
00000040: 2f 38 2e 37 2e 31 0d 0a 41 63 63 65 70 74 3a 20  /8.7.1..Accept:
00000050: 2a 2f 2a 0d 0a 43 6f 6e 74 65 6e 74 2d 54 79 70  */*..Content-Typ
00000060: 65 3a 20 61 70 70 6c 69 63 61 74 69 6f 6e 2f 6a  e: application/j
00000070: 73 6f 6e 0d 0a 43 6f 6e 74 65 6e 74 2d 4c 65 6e  son..Content-Len
00000080: 67 74 68 3a 20 33 32 0d 0a 0d 0a 7b 22 63 69 74  gth: 32....{"cit
00000090: 79 22 3a 22 4f 73 6c 6f 22 2c 22 75 6e 69 74 73  y":"Oslo","units
000000a0: 22 3a 22 4d 45 54 52 49 43 22 7d                 ":"METRIC"}
```

`0d 0a` ends each line; `0d 0a 0d 0a` at offset `0x87` is the end of the last header plus the empty line. The body starts at `0x8b` with `7b` (`{`), and `Content-Length: 32` is written as the two ASCII digits `33 32`: in HTTP/1.1 even numbers are text.

## The Requirement of the Host Header

Under HTTP/1.0, the Host header was optional. However, HTTP/1.1 made Host mandatory. This allows a single web server with a single IP address to host multiple domain names (Name-Based Virtual Hosting). Without the Host header, the server cannot determine which virtual host should process the request.

### Why the server can't tell otherwise

When a browser opens `http://weather.example/`, three things happen, and only the last one carries the name:
1. **DNS** turns `weather.example` into an IP address, say `203.0.113.7`. `payments.example` may resolve to the same address.
2. **TCP** connects to `203.0.113.7` on port 80. A TCP connection is identified only by addresses and ports, so the server sees a connection to `203.0.113.7:80`, nothing more.
3. **HTTP** sends `Host: weather.example` in the request. This is the first and only point where the name the user typed reaches the server.

Before `Host`, every website needed its own IP address. With it, one address can serve thousands of sites, which is how shared hosting, CDNs and cloud load balancers work.

### Examples, captured

These were captured like the rest of the page, through the recording proxy, against a small Node.js server that serves two sites on one address and port, `127.0.0.1:8090`:
- `weather.example` answers with a forecast;
- `payments.example` answers with a balance;
- anything else gets a default answer.

The server picks the site from the `Host` header (or from the request target, in example 4) and logs what it saw. `curl --resolve` points both names at `127.0.0.1` without needing DNS.

**1. Two names, one address.** `curl --resolve weather.example:8090:127.0.0.1 http://weather.example:8090/` and the same for `payments.example`. Both connect to exactly the same address and port; the requests differ only in one line:

```text
GET / HTTP/1.1\r\n
Host: weather.example:8090\r\n
User-Agent: curl/8.7.1\r\n
Accept: */*\r\n
\r\n
```

```text
GET / HTTP/1.1\r\n
Host: payments.example:8090\r\n
User-Agent: curl/8.7.1\r\n
Accept: */*\r\n
\r\n
```

And the server answers each with a different site:

```text
{"site":"weather","forecast":{"city":"Oslo","high":4}}
{"site":"payments","balance":{"currency":"EUR","amountMinor":1050}}
```

`Host` includes the port, `:8090`, because it isn't the scheme's default (80 for `http`, 443 for `https`); the server strips it before looking the name up. Same IP, same port, same path `/`: without the `Host` line, these two requests would be identical bytes, and the server could only ever serve one of the two sites.

**2. HTTP/1.1 without `Host`: rejected.** Sent from a raw socket, because curl always adds `Host`:

```text
GET / HTTP/1.1\r\n
User-Agent: raw-socket\r\n
\r\n
```

```text
HTTP/1.1 400 Bad Request\r\n
Connection: close\r\n
Date: Mon, 30 Nov 2026 20:17:29 GMT\r\n
Transfer-Encoding: chunked\r\n
\r\n
0\r\n
\r\n
```

RFC 9112 requires a server to answer an HTTP/1.1 request without `Host` with `400 Bad Request`, and Node does: its parser rejected the request before the application's handler ran (the server's log has no entry for it). The body is empty, sent as a single zero-size chunk, and `Connection: close` ends the connection.

**3. HTTP/1.0 without `Host`: allowed, so the default site answers.** The same request, labelled `HTTP/1.0`:

```text
GET / HTTP/1.0\r\n
User-Agent: raw-socket\r\n
\r\n
```

```text
HTTP/1.1 200 OK\r\n
Content-Type: application/json\r\n
Date: Mon, 30 Nov 2026 20:17:29 GMT\r\n
Connection: close\r\n
\r\n
{"site":"default","note":"no virtual host matched"}
```

HTTP/1.0 didn't require `Host`, so Node accepts it. The server has no name to look up, and can only fall back to a default site. This is exactly the problem the header solved: an HTTP/1.0 client without `Host` can't reach `weather.example` or `payments.example` on a shared address at all.

Two more details:
- **The response has no `Content-Length`.** HTTP/1.0 has no persistent connections by default, so Node closes the connection after the body. That close is what ends the body: the fourth rule in [Where the body ends](#where-the-body-ends).
- **The status line says `HTTP/1.1`.** It states the version the server supports; the server still answers within what an HTTP/1.0 client understands.

**4. An absolute URL as the target: the target wins.** A request sent to a forward proxy names the whole URL in the request line (the *absolute form*). Here it disagrees with `Host`:

```text
GET http://payments.example/ HTTP/1.1\r\n
Host: weather.example\r\n
User-Agent: raw-socket\r\n
\r\n
```

```text
{"site":"payments","balance":{"currency":"EUR","amountMinor":1050}}
```

RFC 9112 (section 3.2.2) says a server receiving the absolute form must ignore `Host` and use the authority in the target, here `payments.example`. Node passes the full URL to the application (`req.url` was `http://payments.example/`), and this server applied the rule itself:

```javascript
const absolute = /^https?:\/\//i.test(req.url);
const authority = absolute ? new URL(req.url).host : (req.headers.host || '');
```

Every hop has to apply the same rule: a proxy that routed on `Host` while the server behind it used the target would send the request to one site, while the server answered for another.

**5. Two `Host` headers: an ambiguity Node let through.** The RFC also requires `400` for a request with more than one `Host`:

```text
GET / HTTP/1.1\r\n
Host: weather.example\r\n
Host: payments.example\r\n
User-Agent: raw-socket\r\n
\r\n
```

```text
{"site":"weather","forecast":{"city":"Oslo","high":4}}
```

Node v26.13.0 accepted it. Its parsed headers kept the first value, `weather.example`, and silently dropped the second. If a proxy in front of it kept the last value instead, the proxy would route and apply rules for `payments.example` while the application served `weather.example`. That's the kind of disagreement described under [Failure mechanism](wire-protocols.md#versioning-inspection-and-failure-modes). The safe choice is to reject such a request at the first hop.

### How the server chooses the site

| Request | What decides the site | Captured result |
|---|---|---|
| HTTP/1.1 with `Host` (origin form, `GET /path`) | the `Host` header, port removed | the matching site (example 1) |
| HTTP/1.1 without `Host` | nothing: the request is invalid | `400 Bad Request` (example 2) |
| HTTP/1.0 without `Host` | nothing: the server's default | the default site (example 3) |
| Absolute form (`GET http://name/path`) | the target's authority; `Host` is ignored | the target's site (example 4) |
| More than one `Host` | nothing: the request is invalid, per the RFC | `400` by the RFC; Node served the first (example 5) |

### HTTPS and HTTP/2

- **HTTPS:** the server has to choose a TLS certificate *before* it can read any HTTP, because the request is encrypted. So the TLS handshake carries the name too, in the Server Name Indication (SNI) field of the client's first message. SNI chooses the certificate, `Host` chooses the site, and the two should match ([domain fronting](wire-protocols.md#versioning-inspection-and-failure-modes) is what happens when they don't).
- **HTTP/2:** `Host` is replaced by the `:authority` pseudo-header. In the [HTTP/2 capture below](#the-same-get-over-http2), the request's header block starts `82 86 41 …`, and `41` begins the literal `:authority` field.

## Handling Request Bodies: The Critical Role of Content-Length

TCP is a continuous byte stream with no internal concept of message boundaries. When sending a POST request with a payload, how does the server know where headers end and where the body starts? More importantly, how does it know when the body is complete?

### The Delimitation Problem

Consider sending this over raw TCP:

```text
POST /login HTTP/1.1
Host: localhost

user=alice&password=secret
```

If you type this manually without declaring body boundaries, the server might read the double `\r\n`, conclude that the request has completed with an empty body, and return a response before you even begin transmitting the body bytes.

### What actually happens

That's exactly what Node did. The request above was sent from a raw socket in two steps: the headers, then half a second later the body, as someone typing it would. Both sends are in the same recorded byte stream:

```text
POST /login HTTP/1.1\r\n
Host: localhost\r\n
\r\n
user=alice&password=secret
```

And everything the server sent back on that connection:

```text
HTTP/1.1 404 Not Found\r\n
Content-Type: text/plain\r\n
Date: Mon, 30 Nov 2026 20:19:11 GMT\r\n
Connection: keep-alive\r\n
Keep-Alive: timeout=5\r\n
Content-Length: 10\r\n
\r\n
not found\x0aHTTP/1.1 400 Bad Request\r\n
Connection: close\r\n
\r\n
```

Two responses, for what the client meant as one request:
1. **The `404` came back before the body was sent.** With neither `Content-Length` nor `Transfer-Encoding`, the server applied the rule that such a request has no body. The empty line ended the request; Node's log shows `bodyLength: 0`. (It's a `404` only because this test server has no `/login` route.)
2. **The body was then read as the next request.** On a kept-alive connection, the next bytes start a new message, so `user=alice&password=secret` was parsed as a request line. It isn't a valid one, so the server answered `400 Bad Request` and closed the connection.

The second point is the dangerous one: the password was handed to the server's parser as if it were a request. A server that logs malformed requests could write it to a log file.

The same request with its length declared:

```text
POST /login HTTP/1.1\r\n
Host: localhost\r\n
Content-Type: application/x-www-form-urlencoded\r\n
Content-Length: 26\r\n
\r\n
user=alice&password=secret
```

```text
HTTP/1.1 404 Not Found\r\n
Content-Type: text/plain\r\n
Date: Mon, 30 Nov 2026 20:19:14 GMT\r\n
Connection: keep-alive\r\n
Keep-Alive: timeout=5\r\n
Content-Length: 10\r\n
\r\n
not found\x0a
```

This time the server sent nothing during the half-second pause: `Content-Length: 26` told it 26 more bytes belonged to the request, so it waited for them. It then handled one request with `bodyLength: 26` and the body `user=alice&password=secret`, and sent one response. `Content-Type` was added too, so the application knows the 26 bytes are form-encoded; the length alone only says how many there are.

### The Content-Length Header

To resolve this ambiguity, HTTP provides two primary framing mechanisms:
- **Content-Length:** Explicitly states the size of the payload in bytes.
- **Chunked Transfer Encoding (`Transfer-Encoding: chunked`):** Used when the payload size is unknown ahead of time (streaming).

When using Content-Length, the server reads the headers until it encounters the double `\r\n`. It then reads precisely the specified number of bytes from the TCP socket buffer before dispatching the payload to the application handler:

```text
bytes 0-109     POST /login HTTP/1.1\r\n                                  read until \r\n\r\n:
                Host: localhost\r\n                                         the header block is
                Content-Type: application/x-www-form-urlencoded\r\n         110 bytes
                Content-Length: 26\r\n
                \r\n
bytes 110-135   user=alice&password=secret                                then exactly 26 bytes
byte 136        (the next request on this connection, if any)             then stop: not one more
```

Step by step, for the login request above:
1. **Buffer until the header block ends.** TCP may deliver the 136 bytes in one piece or several; the server keeps reading until it has seen `\r\n\r\n`, here at the end of byte 109. Everything after that is body, possibly with part of the next request behind it.
2. **Read the length.** `Content-Length: 26` is ASCII text, so the server converts it to a number and checks it's a valid one: only digits, and the same value if the header appears twice.
3. **Read exactly 26 bytes.** If fewer have arrived, it waits for more. If more have arrived, it keeps the rest for the next request instead of passing it on.
4. **Dispatch.** Only now does the handler run, with the complete body `user=alice&password=secret`.

The sender has to know the whole body before writing the header, which is why streaming responses use chunked encoding instead ([Chunked](#chunked)).

**When the number is wrong.** The length is a promise, and the server trusts it. Both mistakes were sent to the same Node server, with the 26-byte body from above:

| Declared | What Node did |
|---|---|
| `Content-Length: 10`, too small | It read 10 bytes, so the application received the body `user=alice`: valid-looking but truncated, and handled as a complete request. The remaining `&password=secret` was parsed as the start of the next request; that failed, so Node answered `400 Bad Request` and closed the connection. |
| `Content-Length: 40`, too large | It waited for 14 more bytes that never came. The client saw no response at all for 3 seconds. Only when the client gave up and closed its side did Node answer `400 Bad Request`, because the body ended short of what was promised. |

The too-small case is the dangerous one: the application acts on wrong data without any error. The too-large case only ties up a connection, which is why servers put limits on waiting. Node's defaults are 60 seconds to receive the headers (`headersTimeout`), 300 seconds for the whole request (`requestTimeout`) and 16 KB of headers (`maxHeaderSize`).

### What About Content-Type?

While Content-Length tells the lower-level transport parser how many bytes to read, Content-Type tells the application layer how to deserialize those bytes:
- **`application/json`:** Parsed by JSON deserializers (e.g., `json.Unmarshal` in Go, `request.json` in Flask, `req.body` with body-parser in Express).
- **`application/x-www-form-urlencoded`:** Parsed into key-value query structures.
- **`multipart/form-data`:** Handled using boundary markers for binary file uploads.

Here are the three bodies captured earlier on this page, each passed to the parser its `Content-Type` names (in Node: `JSON.parse`, `URLSearchParams` and the `formData()` method of the built-in `Response`):

| Capture | `Content-Type` | Body bytes | Parsed result |
|---|---|---|---|
| [02](#content-length) | `application/json` | `{"city":"Oslo","units":"METRIC"}` | `{ city: 'Oslo', units: 'METRIC' }` |
| [03](#form-encoding) | `application/x-www-form-urlencoded` | `city=Z%C3%BCrich&note=a%26b%3Dc` | `{ city: 'Zürich', note: 'a&b=c' }` |
| [04](#multipart) | `multipart/form-data; boundary=…a9PdRNsIGdZB1e9yGs0ecb` | two parts between boundaries | field `city` = `"Oslo"`; file `readings.csv`, `text/csv`, 17 bytes: `"city,high\nOslo,4\n"` |

What each parser does with the bytes:
- **JSON** is a self-describing tree: the parser reads braces, quotes and commas, and builds an object with nested values, numbers, booleans and `null`.
- **Form encoding** is flat: it splits on `&` into pairs and on `=` into name and value, then percent-decodes each, so `%C3%BC` becomes `ü` and `%26` becomes `&`. Every value is a string; there's no nesting and no numbers.
- **Multipart** needs the `boundary` parameter from the header itself: without it, the parser can't find the parts. It splits the body at each `--boundary` line, reads each part's own headers (`Content-Disposition` for the field name and file name, `Content-Type` for a file), and returns the content of each part as it is, byte for byte. That's why it's used for files: binary content isn't escaped, as it would be in JSON (as base64) or in form encoding (as percent-escapes).

**When `Content-Type` is wrong.** Nothing in the bytes says what they are; the parser believes the header. The JSON body from capture 02, read as if it were form-encoded:

```text
{ '{"city":"Oslo","units":"METRIC"}': '' }
```

One field, whose *name* is the whole JSON text, with an empty value, and no error. Frameworks guard against this by choosing the parser from the header and rejecting what they don't expect, usually with `415 Unsupported Media Type`.

A Smithy protocol removes the guesswork by fixing the media type: `awsJson1_0` sends `application/x-amz-json-1.0`, `rpcv2Json` sends `application/json` and `rpcv2Cbor` sends `application/cbor`, so both sides know which codec applies before reading a byte ([One protocol, many formats](wire-protocols.md#one-protocol-many-formats)).

## Where the body ends

The receiver must know where the body ends before it can read the next message on the connection. HTTP/1.1 decides it by these rules, checked in order ([RFC 9112, section 6.3](https://www.rfc-editor.org/rfc/rfc9112#section-6.3)):

1. **Some responses never have a body,** whatever their headers say: the response to `HEAD`, and every `1xx`, `204` and `304` response.
2. **`Transfer-Encoding: chunked`:** the body comes in pieces, each preceded by its size.
3. **`Content-Length`:** the body is exactly that many bytes.
4. **Neither:** a request has no body; a response runs until the server closes the connection.

### `Content-Length`

Capture 02 sends a JSON body with a length stated up front:

```text
POST /forecasts HTTP/1.1\r\n
Host: 127.0.0.1:8080\r\n
User-Agent: curl/8.7.1\r\n
Accept: */*\r\n
Content-Type: application/json\r\n
Content-Length: 32\r\n
\r\n
{"city":"Oslo","units":"METRIC"}
```

```text
HTTP/1.1 201 Created\r\n
Content-Type: application/json\r\n
Date: Mon, 30 Nov 2026 20:09:26 GMT\r\n
Connection: keep-alive\r\n
Keep-Alive: timeout=5\r\n
Content-Length: 30\r\n
\r\n
{"city":"Oslo","created":true}
```

The body has no `\r\n` after it: the length says where it ends, so nothing else is needed. The sender has to know the whole body before sending the headers.

### Chunked

When the sender doesn't know the length in advance, as with a stream or a body generated on the fly, it sends chunks. Capture 06 is a response the server wrote in two parts, 50 ms apart:

```text
HTTP/1.1 200 OK\r\n
Content-Type: text/plain\r\n
Date: Mon, 30 Nov 2026 20:09:26 GMT\r\n
Connection: keep-alive\r\n
Keep-Alive: timeout=5\r\n
Transfer-Encoding: chunked\r\n
\r\n
b\r\n
first part\x0a\r\n
c\r\n
second part\x0a\r\n
0\r\n
\r\n
```

Each chunk is a size **in hexadecimal**, `\r\n`, that many bytes, and `\r\n`: `b` is 11 (`first part` plus its line feed) and `c` is 12. A chunk of size `0` ends the body, followed by optional trailer fields and a final empty line. Node chose chunked by itself, because the handler called `write` before it knew the whole body.

Requests can be chunked too. Capture 05 sends the same JSON as capture 02, with `curl -H "Transfer-Encoding: chunked"`:

```text
POST /forecasts HTTP/1.1\r\n
Host: 127.0.0.1:8080\r\n
User-Agent: curl/8.7.1\r\n
Accept: */*\r\n
Transfer-Encoding: chunked\r\n
Content-Type: application/json\r\n
\r\n
20\r\n
{"city":"Oslo","units":"METRIC"}\r\n
0\r\n
\r\n
```

`20` is hexadecimal for 32. Chunking is only framing: the server's log shows that Node handed the application the same 32 bytes for capture 05 as for capture 02, with the sizes and line endings removed.

### Two requests on one connection

Capture 08 asks for two forecasts with one curl command, and curl reuses the connection. The client sends both requests on one TCP connection, and the server's two responses arrive back to back, with nothing between them:

```text
HTTP/1.1 200 OK\r\n
Content-Type: application/json\r\n
Date: Mon, 30 Nov 2026 20:09:27 GMT\r\n
Connection: keep-alive\r\n
Keep-Alive: timeout=5\r\n
Content-Length: 41\r\n
\r\n
{"city":"Oslo","units":"METRIC","high":4}HTTP/1.1 200 OK\r\n
Content-Type: application/json\r\n
Date: Mon, 30 Nov 2026 20:09:27 GMT\r\n
Connection: keep-alive\r\n
Keep-Alive: timeout=5\r\n
Content-Length: 43\r\n
\r\n
{"city":"Bergen","units":"METRIC","high":4}
```

The second status line starts right after the `}` of the first body. Only `Content-Length: 41` tells the client that the first response ends there; a client that miscounted would read `HTTP/1.1 200 OK` as part of the JSON. This is why getting the body length right matters so much: on a kept-alive connection, every message after a wrong one is misread ([When the two sides disagree](wire-protocols.md#1-message-boundaries-where-does-a-message-end)).

## What's inside the body

Once the body's bytes are found, two headers say how to read them:
- **`Content-Encoding`** says whether they're compressed (`gzip`, `br`, `deflate`). It's removed first.
- **`Content-Type`** says what the bytes are once decompressed: the media type (`application/json`), plus parameters such as `charset` or a multipart `boundary`.

### Form encoding

Capture 03, `curl --data-urlencode "city=Zürich" --data-urlencode "note=a&b=c"`, the encoding HTML forms and the `awsQuery` protocol use:

```text
POST /upload HTTP/1.1\r\n
Host: 127.0.0.1:8080\r\n
User-Agent: curl/8.7.1\r\n
Accept: */*\r\n
Content-Length: 31\r\n
Content-Type: application/x-www-form-urlencoded\r\n
\r\n
city=Z%C3%BCrich&note=a%26b%3Dc
```

`&` separates pairs and `=` separates a name from its value, so those characters inside a value must be escaped: `a&b=c` becomes `a%26b%3Dc`. Non-ASCII text is written as its UTF-8 bytes, each as `%` plus two hex digits: `ü` is `C3 BC`, so `%C3%BC`.

### Multipart

Capture 04 uploads a form field and a file, `curl -F "city=Oslo" -F "file=@readings.csv;type=text/csv"`:

```text
POST /upload HTTP/1.1\r\n
Host: 127.0.0.1:8080\r\n
User-Agent: curl/8.7.1\r\n
Accept: */*\r\n
Content-Length: 320\r\n
Content-Type: multipart/form-data; boundary=------------------------a9PdRNsIGdZB1e9yGs0ecb\r\n
\r\n
--------------------------a9PdRNsIGdZB1e9yGs0ecb\r\n
Content-Disposition: form-data; name="city"\r\n
\r\n
Oslo\r\n
--------------------------a9PdRNsIGdZB1e9yGs0ecb\r\n
Content-Disposition: form-data; name="file"; filename="readings.csv"\r\n
Content-Type: text/csv\r\n
\r\n
city,high\x0aOslo,4\x0a\r\n
--------------------------a9PdRNsIGdZB1e9yGs0ecb--\r\n
```

A multipart body is a sequence of small messages, each with its own headers, an empty line and content: HTTP's grammar again, nested inside the body.
- The `boundary` parameter, chosen at random by curl, separates the parts. Each part starts with `--` plus the boundary, and the last boundary ends with an extra `--`.
- Each part has its own headers: `Content-Disposition` names the form field (and the file name), and the file part has its own `Content-Type`.
- `Content-Length: 320` counts the whole body, boundaries included. The HTTP layer still ends the body by length; only the application reads the boundaries.

The boundary has to be a string that doesn't appear in any part's content, which is why it's long and random.

### Compression

Capture 07, `curl --compressed http://127.0.0.1:8080/gzip`:

```text
GET /gzip HTTP/1.1\r\n
Host: 127.0.0.1:8080\r\n
User-Agent: curl/8.7.1\r\n
Accept: */*\r\n
Accept-Encoding: deflate, gzip\r\n
\r\n
```

```text
HTTP/1.1 200 OK\r\n
Content-Type: application/json\r\n
Content-Encoding: gzip\r\n
Date: Mon, 30 Nov 2026 20:09:27 GMT\r\n
Connection: keep-alive\r\n
Keep-Alive: timeout=5\r\n
Content-Length: 44\r\n
\r\n
\x1f\x8b\x08\x00\x00\x00\x00\x00\x00\x13\xabVJ\xce,\xa9T\xb2R\xf2/\xce\xc9W\xd2Q\xca\xc8L\xcfP\xb22\xa9\x05\x00U\xf9\xb7\xd1\x18\x00\x00\x00
```

- The client offers the encodings it can decode (`Accept-Encoding`); the server names the one it used (`Content-Encoding`).
- `1f 8b` is gzip's magic number, and `08` its compression method (deflate). The last four bytes, `18 00 00 00`, are the original size, little-endian: 24 bytes.
- `Content-Length: 44` counts the *compressed* bytes, because the length belongs to the message, not to the content.
- Compression made this body bigger: 24 bytes of JSON became 44, since gzip adds an 18-byte header and trailer. It pays off only for bodies of a few hundred bytes or more.

### The layers of a body

The receiver peels the body like an onion, each step undoing one layer:

| Order | Layer | Header | Example |
|---|---|---|---|
| 1 | Message framing | `Content-Length` or `Transfer-Encoding: chunked` | find the 44 bytes, or join the chunks |
| 2 | Content coding | `Content-Encoding` | gunzip 44 bytes into 24 |
| 3 | Media type | `Content-Type` | parse the 24 bytes as JSON |
| 4 | Application meaning | the protocol (for Smithy, the protocol trait) | treat `{"city":"Oslo","high":4}` as `GetForecastOutput` |

`Transfer-Encoding` and `Content-Encoding` look alike but sit at different layers. A transfer coding is a property of one hop, which a proxy may remove or add; a content coding is part of the resource, kept end to end.

## How the server takes a request apart

A server receives a stream of bytes and has to rebuild requests from it. These are the steps, in order, with what Node's parser produced for capture 02:

1. **Read until the end of the header block.** Bytes arrive in arbitrary pieces from TCP, so the server buffers them until it finds `\r\n\r\n`. It caps the size it will buffer (Node's default is 16 KB of headers) so that a client can't make it buffer forever.
2. **Split the request line** on single spaces into method, target and version. `POST`, `/forecasts`, `1.1`.
3. **Split each header line** at the first colon into a name and a value, trimming the spaces around the value. Header names are case-insensitive, so servers normalize them. Node keeps both forms:

   ```text
   rawHeaders: [ "Host", "127.0.0.1:8080", "User-Agent", "curl/8.7.1", "Accept", "*/*",
                 "Content-Type", "application/json", "Content-Length", "32" ]
   headers:    { host: "127.0.0.1:8080", "user-agent": "curl/8.7.1", accept: "*/*",
                 "content-type": "application/json", "content-length": "32" }
   ```

4. **Work out where the body ends** from `Transfer-Encoding` and `Content-Length`, by the rules above, and reject a request where they conflict.
5. **Read the body,** removing chunk framing if it's chunked. Node reported `bodyLength: 32` for both capture 02 and the chunked capture 05.
6. **Hand the request to the application,** which routes on method and path, percent-decodes the path and query, removes any `Content-Encoding`, and parses the body by its `Content-Type`.
7. **Start again** at the next byte: on a kept-alive connection, the next request begins right after this one's body.

### A reference parser

Steps 1 to 5 fit in a short parser. This one follows RFC 9112's rules and rejects what it doesn't allow instead of guessing ([Failure mechanism](wire-protocols.md#versioning-inspection-and-failure-modes)); it isn't hardened for production, which needs limits, timeouts and much more:

```python
import re

TOKEN = re.compile(rb"^[!#$%&'*+\-.^_`|~0-9A-Za-z]+$")

class BadRequest(Exception):
    pass

def read_line(buf, pos):
    """One line, ending in CRLF. Returns (line, position after the CRLF)."""
    end = buf.find(b"\r\n", pos)
    if end < 0:
        raise BadRequest("no CRLF: message incomplete")
    return buf[pos:end], end + 2

def parse_request(buf, pos=0):
    """Parse one HTTP/1.1 request starting at pos. Returns (request, position of the next request)."""
    # 1. Request line: method SP request-target SP HTTP-version
    line, pos = read_line(buf, pos)
    parts = line.split(b" ")
    if len(parts) != 3 or not TOKEN.match(parts[0]) or not re.match(rb"^HTTP/\d\.\d$", parts[2]):
        raise BadRequest(f"bad request line: {line!r}")
    method, target, version = (p.decode("ascii") for p in parts)

    # 2. Header fields: name ":" OWS value OWS, until an empty line
    headers = []
    while True:
        line, pos = read_line(buf, pos)
        if line == b"":
            break
        name, sep, value = line.partition(b":")
        if not sep or not TOKEN.match(name):          # rejects "Name : value" and folded lines
            raise BadRequest(f"bad header line: {line!r}")
        headers.append((name.decode("ascii").lower(), value.strip(b" \t").decode("latin-1")))

    def values(name):
        return [v for n, v in headers if n == name]

    # 3. Body length (RFC 9112, section 6.3)
    te, cl = values("transfer-encoding"), values("content-length")
    if te and cl:
        raise BadRequest("both Transfer-Encoding and Content-Length")
    if te:
        if te[-1].split(",")[-1].strip().lower() != "chunked":
            raise BadRequest("Transfer-Encoding without chunked last")
        body, pos = read_chunked(buf, pos)
    elif cl:
        if len(set(cl)) != 1 or not cl[0].isdigit():
            raise BadRequest(f"bad Content-Length: {cl}")
        n = int(cl[0])
        if len(buf) - pos < n:
            raise BadRequest("body incomplete")
        body, pos = buf[pos:pos + n], pos + n
    else:
        body = b""                                     # a request with neither has no body

    path, _, query = target.partition("?")
    return {"method": method, "path": path, "query": query, "version": version,
            "headers": headers, "body": body}, pos

def read_chunked(buf, pos):
    """chunk = hex-size CRLF data CRLF, repeated; ends with size 0, optional trailers, CRLF."""
    body = b""
    while True:
        line, pos = read_line(buf, pos)
        size_text = line.split(b";")[0].strip()        # ";ext=..." chunk extensions are ignored
        if not re.match(rb"^[0-9A-Fa-f]+$", size_text):
            raise BadRequest(f"bad chunk size: {line!r}")
        size = int(size_text, 16)
        if size == 0:
            while True:                                # trailer fields, then the final CRLF
                line, pos = read_line(buf, pos)
                if line == b"":
                    return body, pos
        body += buf[pos:pos + size]
        if buf[pos + size:pos + size + 2] != b"\r\n":
            raise BadRequest("chunk not followed by CRLF")
        pos += size + 2
```

Run over the captured bytes, looping while bytes remain, it finds the same requests Node did:

```text
02 POST /forecasts '' body= b'{"city":"Oslo","units":"METRIC"}'
05 POST /forecasts '' body= b'{"city":"Oslo","units":"METRIC"}'
08 GET /forecasts/Oslo 'units=METRIC' body= b''
08 GET /forecasts/Bergen 'units=METRIC' body= b''
10 400 Bad Request: both Transfer-Encoding and Content-Length
```

The chunked request (05) yields the same body as the `Content-Length` one (02); capture 08's bytes hold two requests; and capture 10 is rejected, as the next section shows Node doing too.

### An ambiguous request is rejected

Capture 10 is the request-smuggling example from [When the two sides disagree](wire-protocols.md#1-message-boundaries-where-does-a-message-end), sent from a raw socket because curl won't produce it:

```text
POST /forecasts HTTP/1.1\r\n
Host: 127.0.0.1:8080\r\n
Content-Length: 6\r\n
Transfer-Encoding: chunked\r\n
\r\n
0\r\n
\r\n
G
```

```text
HTTP/1.1 400 Bad Request\r\n
Connection: close\r\n
\r\n
```

Node refuses it and closes the connection: the request never reached the application (the server's log has no entry for it), and `Connection: close` means the leftover `G` can't be read as the start of another request.

## The same GET over HTTP/2

HTTP/2 keeps HTTP's meaning (methods, paths, headers, status codes) and replaces the text encoding with binary **frames**. The same `GET /forecasts/Oslo?units=METRIC`, sent with `curl --http2-prior-knowledge` to Node's `http2` server over cleartext HTTP/2 (`h2c`), decoded frame by frame:

```text
client → server, 134 bytes
  PRI * HTTP/2.0\r\n\r\nSM\r\n\r\n                      the connection preface, 24 bytes
  00 00 12 04 00 00 00 00 00  SETTINGS       len 18  stream 0  the client's settings
  00 00 04 08 00 00 00 00 00  WINDOW_UPDATE  len 4   stream 0  flow-control credit
  00 00 34 01 05 00 00 00 01  HEADERS        len 52  stream 1  the request; flags END_STREAM + END_HEADERS
  00 00 00 04 01 00 00 00 00  SETTINGS       len 0   stream 0  flags ACK: the server's settings received

server → client, 115 bytes
  00 00 00 04 00 00 00 00 00  SETTINGS       len 0   stream 0  the server's settings (all defaults)
  00 00 00 04 01 00 00 00 00  SETTINGS       len 0   stream 0  flags ACK
  00 00 26 01 04 00 00 00 01  HEADERS        len 38  stream 1  the response headers; flags END_HEADERS
  00 00 29 00 01 00 00 00 01  DATA           len 41  stream 1  the body; flags END_STREAM
                              {"city":"Oslo","units":"METRIC","high":4}
```

Every frame starts with the same 9 bytes: a 3-byte length, a 1-byte type, a 1-byte flags field and a 4-byte stream id. So the receiver always knows where a frame ends before reading it, and there's no `\r\n`, no `Content-Length` and no chunking to get wrong.

The headers are compressed with HPACK ([RFC 7541](https://www.rfc-editor.org/rfc/rfc7541)), so they're no longer readable text:
- The request's `HEADERS` payload starts `82 86 41 8a …`. `82` is the single byte for entry 2 of HPACK's static table, `:method: GET`, and `86` is entry 6, `:scheme: http`. `41` starts a literal `:authority` with a Huffman-coded value.
- The response's starts with `88`: entry 8, `:status: 200`.
- The request line and the status line are gone. They became **pseudo-headers** whose names start with a colon: `:method`, `:scheme`, `:authority`, `:path` and `:status`.

The body is the same 41 bytes of JSON as in HTTP/1.1, in a `DATA` frame. Its end is marked by the `END_STREAM` flag, not by a length header.

| | HTTP/1.1 | HTTP/2 |
|---|---|---|
| Encoding | text lines ending in `\r\n` | binary frames with a 9-byte header |
| Where a message ends | `Content-Length`, chunked, or connection close | frame lengths, and the `END_STREAM` flag |
| Request line, status line | text: `GET /path HTTP/1.1`, `HTTP/1.1 200 OK` | pseudo-headers: `:method`, `:path`, `:status` |
| Headers | plain text, repeated on every request | HPACK-compressed, with a table shared across the connection |
| Several requests at once | one at a time per connection | many, interleaved as streams (1, 3, 5…) |
| Body | raw bytes after the empty line | `DATA` frames |

That's why HTTP/2 isn't open to the framing ambiguities of HTTP/1.1 between two HTTP/2 peers, and why a proxy that translates HTTP/2 into HTTP/1.1 brings them back ([failure examples](wire-protocols.md#versioning-inspection-and-failure-modes)).

## How this connects to Smithy

A Smithy runtime sits on top of all of this. The HTTP client or server does the steps above, framing, decompression, and splitting headers, and hands over a method, a path, headers and body bytes. The protocol then maps those onto an operation, and the codec decodes the body ([The operation-to-HTTP mapping](wire-protocols.md#the-operation-to-http-mapping), [The protocol stack](protocol-stack.md)). This repo's runtime uses the JDK's `java.net.http.HttpClient` for that bottom layer.

## Further reading

- [RFC 9110: HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110): methods, status codes, header fields, content coding
- [RFC 9112: HTTP/1.1](https://www.rfc-editor.org/rfc/rfc9112): the message syntax on this page, and section 6.3 on body length
- [RFC 9113: HTTP/2](https://www.rfc-editor.org/rfc/rfc9113) and [RFC 7541: HPACK](https://www.rfc-editor.org/rfc/rfc7541)
- [RFC 7578: multipart/form-data](https://www.rfc-editor.org/rfc/rfc7578), [RFC 3986: URIs and percent-encoding](https://www.rfc-editor.org/rfc/rfc3986), [RFC 1952: gzip](https://www.rfc-editor.org/rfc/rfc1952)
- [HTTP, data formats and protocols](http-and-formats.md), [Wire protocols](wire-protocols.md)

Back to [the overview](README.md).
