# Wire protocols: PostgreSQL, Redis, MongoDB, Kafka, SSH and HTTP

A **wire protocol** is the set of message formats and rules that two systems use to exchange data over a network. It defines how bytes are arranged, framed and interpreted on the wire, so different implementations can interoperate, and a gateway or proxy can inspect, forward or block traffic correctly.

Interoperability: two programs written in different languages, by different people, can talk to each other because they agree on the protocol. Any client that speaks PostgreSQL's protocol can use any PostgreSQL server, and any server that speaks it, PostgreSQL or not, can serve those clients ([A protocol, not a product](#a-protocol-not-a-product-other-servers-and-clients)).

Inspection: a program in the middle that knows the protocol can work with whole messages instead of opaque bytes. For example:
- PgBouncer and Amazon RDS Proxy read PostgreSQL's messages to pool connections, handing a server connection to a new client between transactions.
- Envoy has filters for the PostgreSQL, Redis, MongoDB and Kafka protocols. They count and route requests by command or topic, and can reject the ones a policy forbids.
- An API gateway reads HTTP's method, path and headers to route, authenticate and rate-limit requests.

A proxy that only sees bytes can still forward them, but it can't tell where one message ends or what it asks for. Encryption limits this too: inside TLS, only a proxy that terminates TLS can read the messages. In SSH, after the key exchange, not even the packet lengths are visible ([SSH](#ssh)).

This page takes six real protocols apart, with bytes captured from real exchanges: **PostgreSQL**, **Redis**, **MongoDB**, **Kafka**, **SSH** and **HTTP** (where Smithy's protocols live).

## Why framing and interpretation matter on the network

The most important job of a wire protocol is to turn an unreliable byte stream or packet exchange into structured communication. Framing tells a receiver where one message ends and the next begins, while encoding rules determine how values such as integers, strings, flags and identifiers are represented on the wire.

These details matter because middleboxes and intermediaries often depend on them. A gateway, proxy or broker must understand the message structure well enough to forward traffic, enforce policy, or terminate unsupported messages without corrupting the exchange.

## Interoperability across implementations

Wire protocols become valuable when multiple products, languages or services need to communicate reliably. A protocol specification reduces ambiguity so that independent implementations can be built against the same rules, even if their internal data models, memory layouts or programming languages differ.

That is why a wire protocol is usually specified separately from any one implementation. The protocol defines the external contract, while each product decides how to translate its internal state into wire-compatible messages and back again.

## Versioning, inspection and failure modes

Wire protocols age over time, so they usually need version negotiation, extensibility rules or backward-compatible parsing behavior. If those rules are weak, new features can break older clients, older servers may reject newer fields, or intermediaries may mishandle traffic they do not fully understand.

**Failure mechanism:** Attackers and malformed clients exploit ambiguities in framing, encoding or version handling, or they send edge-case messages that one parser accepts and another rejects. That disagreement can hide malicious content, break inspection logic or cause downstream systems to process unexpected data.

Some real examples, each a case of two parsers reading the same bytes differently:

| Ambiguity | Example | What goes wrong |
|---|---|---|
| Framing | **HTTP request smuggling:** a request with both `Content-Length` and `Transfer-Encoding: chunked` | The proxy and the server end the body in different places, so leftover bytes become a second, hidden request that the proxy never inspected ([details below](#1-message-boundaries-where-does-a-message-end)). |
| Framing | **SMTP smuggling** (2023): `\n.\n` accepted as the end of a message where the standard says `\r\n.\r\n` | The outbound server sees one email and the receiving server two. The hidden second email really was sent by the legitimate outbound server, so SPF checks pass even when its `From` is forged as another domain that server sends for. |
| Framing, across versions | **HTTP/2 downgrade smuggling:** a proxy accepts HTTP/2 from the client and forwards HTTP/1.1 to the server | HTTP/2 frames carry their own lengths, so a header value containing `\r\n` is harmless there. If the proxy copies it into HTTP/1.1 text unchecked, it becomes a new header or a new request on the back-end connection. |
| Encoding | **Duplicate JSON keys:** `{"role": "user", "role": "admin"}` | The JSON specification leaves duplicates undefined. A validator that keeps the first value approves `user`; a back end whose parser keeps the last one acts on `admin`. |
| Encoding | **Overlong UTF-8:** `/` written as the two bytes `C0 AF` instead of `2F` | A path filter that searches for `../` doesn't match, but a decoder that accepts overlong forms turns it back into `../`. This was a real directory traversal in old versions of Microsoft IIS; strict UTF-8 decoders now reject overlong forms. |
| Encoding | **An embedded NUL:** a file name `report.php%00.jpg` | A check written in a language with counted strings sees a name ending in `.jpg`. Code that treats NUL as the end of a C string opens `report.php`. |
| Version handling | **TLS downgrade, POODLE** (2014) | Clients retried a failed handshake with an older protocol version. An attacker in the middle could force that failure and push the connection down to SSL 3.0, whose padding could then be attacked. The fix was a signal (`TLS_FALLBACK_SCSV`) that lets the server refuse a downgrade it didn't ask for. |
| Inspection vs routing | **Domain fronting:** TLS `SNI` names an allowed domain, the HTTP `Host` header inside names another | A filter that inspects only the unencrypted SNI lets the connection through; the CDN routes by `Host` to the hidden destination. |

The defences are the same in every case:
- parse strictly, and reject what the specification doesn't allow instead of guessing;
- make every hop (proxy, gateway, server) parse the same way, or have the first hop rewrite the message into one canonical form;
- treat an ambiguous message as an error, as RFC 9112 now requires for a request with both `Content-Length` and `Transfer-Encoding`.

## What a wire protocol is made of

| Component | What it does | In this page |
|---|---|---|
| **Data encoding** | Turns values into bytes: text or binary, fixed-width or variable-length | Postgres sends `1050` as the text `"1050"`; Kafka writes lengths as varints |
| **Message formatting** | Frames each message so the receiver knows where it ends and what it is: headers, lengths, type tags, metadata | Postgres: a type letter and a length; Redis: a type character and `\r\n`; Kafka: a size prefix and an API key |
| **Error handling** | Says what went wrong, in a form a program can act on | Postgres `SQLSTATE 42P01`, Redis `-WRONGTYPE`, MongoDB `code 11000`, Kafka error codes, HTTP status codes |
| **Authentication** | Proves who the parties are before (or with) each request | SCRAM-SHA-256 in Postgres and MongoDB, `AUTH` in Redis, SASL in Kafka, public keys in SSH, SigV4 in HTTP |

Most protocols also need a way to match a reply to its request, and some keep **session state** (the logged-in user, settings, open transactions) for the life of a connection.

"Error handling" covers two different things:
- **Transmission errors** (corrupted or lost bytes) are mostly handled below the application protocol. TCP has a checksum and retransmits lost segments; TLS rejects any record that was changed. Few application protocols add their own check: Kafka puts a CRC-32C on every record batch, because batches are also stored on disk and copied between brokers, and SSH puts a MAC on every packet, because it provides the encryption itself.
- **Application errors** (no such table, wrong password, wrong type) are reported, not corrected: the protocol defines how a server tells the client, so the client can retry, give up or show a message.

**Wire format and wire protocol.** A wire format says what the bytes of one message mean. A wire protocol is the whole conversation: which messages exist, in what order, how errors and authentication work. Confluent's wire format, for example, describes one Kafka message value ([Protobuf schemas and Confluent's wire format](protobuf-schema.md)); Kafka's protocol carries it without looking inside ([below](#kafka)). Smithy draws the same line between a codec and a protocol ([Protocols are not wire formats](http-and-formats.md#protocols-are-not-wire-formats)), and one protocol can carry several formats ([One protocol, many formats](#one-protocol-many-formats)).

## The six side by side

|  | PostgreSQL | Redis | MongoDB | Kafka | SSH | HTTP/1.1 (Smithy protocols) |
|---|---|---|---|---|---|---|
| Port | 5432 | 6379 | 27017 | 9092 | 22 | 80 / 443 |
| Framing | A type letter and an int32 length | A type character; lines end in `\r\n`; bulk strings have a length | A 16-byte header with an int32 length | An int32 size before every request and response | A version line, then packets with a uint32 length and padding | Header lines, a blank line, then `Content-Length` bytes or chunks |
| Encoding | Binary framing; values as text by default, binary on request | Text | BSON: binary, little-endian, with field names | Binary: fixed-width integers, varints, length-prefixed strings | Binary; encrypted after the key exchange | Text headers; the body in the protocol's format (JSON, XML, CBOR, form) |
| Matching replies | In order | In order | `responseTo` = the request's `requestID` | A correlation id in each request and its response | Per channel, in order | In order (HTTP/2: a stream id) |
| Errors | `ErrorResponse` with an SQLSTATE code | `-CODE message` | `ok: 0` with a code, or `writeErrors` | An int16 error code per topic and partition | `DISCONNECT` with a reason; per-packet MAC | Status code, plus a typed error in the body |
| Authentication | In the protocol, once per connection: SCRAM-SHA-256, and others | A command, once per connection: `AUTH` or `HELLO` | Commands, once per connection: SCRAM-SHA-256 via `saslStart` | SASL requests, or TLS client certificates, once per connection | Inside the encryption: public key, password, and others | A header on every request: SigV4, a bearer token |
| Session state | A lot: user, settings, transaction, prepared statements | Some: user, selected database, protocol version | Some: user, and sessions by `lsid` | Little beyond authentication | A lot: keys, channels | None: each request stands alone |

## Why Databases Build Custom Protocols

Databases like MySQL, PostgreSQL, and Redis do not use standard HTTP for their primary query engine:
- **MySQL / PostgreSQL Wire Protocols:** Use optimized binary packet structures containing length prefixes, sequence numbers, parameter type markers, and raw byte buffers for tabular data.
- **Redis (RESP):** Uses prefix bytes (`+` for simple strings, `-` for errors, `:` for integers, `$` for bulk strings, `*` for arrays) to allow fast, allocation-free parsing in C without complex regex or string searches.

Because these protocols are proprietary to the storage engines, developers cannot query MySQL or Redis directly via a standard web browser. Instead, engineers install dedicated database drivers or client SDKs.

How those points look in the captures on this page:
- **Length prefixes and type markers:** every PostgreSQL message is a type letter and a 4-byte length ([Message formatting](#message-formatting)). The `Parse` message of the extended query protocol carries a type OID for each parameter, `1043` (varchar) in the capture ([The extended query protocol](#the-extended-query-protocol)), and `RowDescription` a type OID for each column, such as `20` (int8) ([Data encoding: a simple query](#data-encoding-a-simple-query)).
- **Sequence numbers are MySQL's, not PostgreSQL's.** Each MySQL packet starts with a 3-byte length and a 1-byte sequence id, which counts the packets of one exchange. PostgreSQL has no sequence number: replies come back in the order of the requests.
- **Raw bytes for values:** PostgreSQL sends column values as text by default (`1050` travels as the four characters `"1050"`), and as binary only when the client asks for it. Either way, each value is length-prefixed, so it's copied out without scanning.
- **Redis's prefix bytes:** the first byte of every RESP value says its type, and bulk strings carry their length, so a C parser switches on one byte and copies a known number of bytes ([Redis](#redis)).

What a database protocol gets that HTTP wouldn't give it:
- **Small messages.** A PostgreSQL `Query` for `SELECT 1` is 14 bytes in all. The smallest `GET` in [HTTP on the wire](http.md#a-get-byte-by-byte) has a 104-byte header block before any data. For a database answering many small queries a second over one connection, that overhead adds up.
- **A session.** The logged-in user, open transactions, prepared statements and settings live on the connection, for its whole life. HTTP is built for each request standing alone.
- **Many replies to one request.** A query streams back a row description, any number of `DataRow`s and a completion message. Redis can push messages for subscriptions at any time.

"Proprietary" should be read as *specific to one engine*, not *secret*: the PostgreSQL, MySQL and RESP protocols are all publicly documented, and other products implement them, which is how CockroachDB serves PostgreSQL clients and Valkey serves Redis clients ([A protocol, not a product](#a-protocol-not-a-product-other-servers-and-clients)).

The browser limit is real, though, and it's about what browsers allow, not about secrecy: a web page can open HTTP(S) and WebSocket connections, but not a raw TCP connection, so it can't speak a database protocol at all. When a browser or an edge function needs a database, something speaks HTTP in front of it:
- an application's own API, the usual case, which also keeps the database off the public internet;
- a gateway that turns HTTP into queries, such as PostgREST, which generates a REST API from a PostgreSQL schema;
- a database service with an HTTP interface, such as Upstash's REST API for Redis, or Neon's serverless driver, which sends PostgreSQL queries over HTTP or WebSockets.

## How these were captured

Every exchange on this page was sent by a real client to a real server on 2026-11-30, through a small TCP proxy that recorded the bytes in both directions:

| Protocol | Server | Client |
|---|---|---|
| PostgreSQL | PostgreSQL 18.7 in Docker (`postgres:18-alpine`), password authentication | the PostgreSQL JDBC driver 42.7.14 |
| Redis | Redis 8.4.8 in Docker (`redis:8.4-alpine`), `--requirepass` | Jedis 8.0.2 |
| MongoDB | MongoDB 8.0.38 in Docker (`mongo:8.0`), with a root user | the MongoDB Java driver 5.5.1 |
| Kafka | Apache Kafka 4.4.0 in Docker, one node | `kafka-clients` 4.0.0 with Confluent's Avro serializer |
| SSH | OpenSSH 9.7 in Docker (`alpine:3.20`) | OpenSSH 10.5, with a throwaway Ed25519 key |

TLS was turned off so the bytes could be read. In production, all of these except SSH run inside TLS, which hides everything shown here from anyone between the client and the server; SSH does its own encryption, which the capture shows. The password in these captures is a throwaway one.

## PostgreSQL

PostgreSQL's frontend/backend protocol, version 3.0, has been in use since PostgreSQL 7.4 (2003). PostgreSQL 18 added version 3.2, whose main change is a longer key for cancelling queries; the JDBC driver here asked for 3.0.

### Message formatting

Every message after the first has the same frame:

```text
+------------------------+------------------------------------------+------------------------+
| Byte 0                 | Bytes 1-4                                | Bytes 5 to end         |
+------------------------+------------------------------------------+------------------------+
| Type: one ASCII letter | Length: int32, big-endian, counts itself | Body: length - 4 bytes |
+------------------------+------------------------------------------+------------------------+
```

The length counts itself but not the type byte, so a receiver reads 5 bytes, then `length - 4` more. The type letter says what the body is: `Q` is a query from the client, `T` a row description from the server. The same letter can mean different things in each direction (`D` is Describe from the client, DataRow from the server).

The client's first message is the exception: it has no type byte, because a server must also accept other first messages (a request to start TLS, or to cancel a query), which are told apart by a code in the body. The startup message from the capture:

```text
+-----------------------------+------------------------------------------------------+
| Bytes                       | Meaning                                              |
+-----------------------------+------------------------------------------------------+
| 00 00 00 50                 | length 80 (no type byte: the first message has none) |
| 00 03 00 00                 | protocol version 3.0                                 |
| user\0app\0                 | parameters: name\0value\0 pairs ...                  |
| database\0shop\0            |   ... the database to connect to ...                 |
| client_encoding\0UTF8\0 ... |   ... and session settings                           |
| \0                          | end of the parameters                                |
+-----------------------------+------------------------------------------------------+
```

### Authentication: SCRAM-SHA-256

The server answers the startup message by asking for authentication. PostgreSQL 14 and later default to SCRAM-SHA-256 (RFC 7677), a challenge and response in which **the password never crosses the wire**:

```text
+-----+-------------------------------------+-------------------------------------------+
| Dir | Message                             | What it carries                           |
+-----+-------------------------------------+-------------------------------------------+
| S>C | 'R' AuthenticationSASL (10)         | the mechanisms on offer: SCRAM-SHA-256    |
| C>S | 'p' SASLInitialResponse             | mechanism, then n,,n=*,r=<client nonce>   |
| S>C | 'R' AuthenticationSASLContinue (11) | r=<both nonces>,s=<salt>,i=4096           |
| C>S | 'p' SASLResponse                    | c=biws,r=<both nonces>,p=<client proof>   |
| S>C | 'R' AuthenticationSASLFinal (12)    | v=<server signature>                      |
| S>C | 'R' AuthenticationOk (0)            | logged in                                 |
| S>C | 'S' ParameterStatus x 15            | server settings: server_version 18.7, ... |
| S>C | 'K' BackendKeyData                  | process id and secret key, for cancelling |
| S>C | 'Z' ReadyForQuery                   | I: idle, ready for a query                |
+-----+-------------------------------------+-------------------------------------------+
```

From the capture:

```text
S>C  R  \0\0\0\n SCRAM-SHA-256\0\0
C>S  p  SCRAM-SHA-256\0 \0\0\0! n,,n=*,r=c\S_"g@F}<ZUK#DS"aOq6X4(
S>C  R  \0\0\0\x0B r=c\S_"g@F}<ZUK#DS"aOq6X4(FVyGXE84j3mV9u13+6RSN10X,
            s=D9Z/UA+gJtz4kwBuwG/xdw==,i=4096
C>S  p  c=biws,r=c\S_"g@F}<ZUK#DS"aOq6X4(FVyGXE84j3mV9u13+6RSN10X,
         p=j8sO7gufrDbWS5RlVmQZqbqoaGXRULoqdyGFzA9VQMM=
S>C  R  \0\0\0\x0C v=r5vip7+tIkNY0j6hv3PeidJ+Nw+XK58UNI25+JR3wF8=
S>C  R  \0\0\0\0
```

- Each side adds a random nonce (`r=`), so a recorded exchange can't be replayed.
- The server sends the salt (`s=`) and iteration count (`i=4096`) it stored the password with. The client derives a key from the password with them and sends a proof (`p=`) that it knows the password.
- The server's last message (`v=`) proves the server knows the stored key too: authentication goes both ways.
- `c=biws` is base64 for `n,,`: no channel binding. Over TLS, the `SCRAM-SHA-256-PLUS` variant binds the login to the TLS connection, so it can't be relayed through a man in the middle.

After `AuthenticationOk`, the server sends 15 `ParameterStatus` messages (its version, time zone, encoding and other settings), a `BackendKeyData` message, and `ReadyForQuery`. The key in `BackendKeyData` is how a query is cancelled: the client opens a *second* connection and sends a cancel request with the key, because the first connection is busy.

A wrong password fails at the proof, with a `FATAL` error, and the server closes the connection:

```text
S>C  E  SFATAL\0VFATAL\0C28P01\0Mpassword authentication failed for user "app"\0
         Fauth.c\0L317\0Rauth_failed\0\0
```

### Data encoding: a simple query

The simple query protocol sends SQL as text in one `Q` message:

```text
C>S  Q  SELECT amount_minor, currency FROM payments WHERE id = 'pay_8Kf2Qx7Lm4Np9Rs3Tv6W'\0
S>C  T  RowDescription: 2 columns
S>C  D  DataRow: "1050", "EUR"
S>C  C  SELECT 1\0
S>C  Z  I
```

The row description tells the client the columns' names and types:

```text
+--------------------+--------------------------------------------------+
| Bytes              | Meaning                                          |
+--------------------+--------------------------------------------------+
| 54 00 00 00 40     | 'T' RowDescription, length 64                    |
| 00 02              | 2 columns                                        |
| amount_minor\0     | column 1: name                                   |
| 00 00 40 01  00 02 |   table OID 16385, column number 2               |
| 00 00 00 14  00 08 |   type OID 20 (int8), 8 bytes wide               |
| FF FF FF FF  00 00 |   no type modifier, format 0 (text)              |
| currency\0         | column 2: name                                   |
| 00 00 40 01  00 03 |   table OID 16385, column number 3               |
| 00 00 04 12  FF FF |   type OID 1042 (char(n)), variable width        |
| 00 00 00 07  00 00 |   type modifier 7 (char(3) + 4), format 0 (text) |
+--------------------+--------------------------------------------------+
```

The row itself:

```text
+--------------------------+-------------------------------------------+
| Bytes                    | Meaning                                   |
+--------------------------+-------------------------------------------+
| 44 00 00 00 15           | 'D' DataRow, length 21                    |
| 00 02                    | 2 values                                  |
| 00 00 00 04  31 30 35 30 | length 4, "1050" (a bigint, sent as text) |
| 00 00 00 03  45 55 52    | length 3, "EUR"                           |
+--------------------------+-------------------------------------------+
```

- **Values are text by default.** The `bigint` 1050 arrives as the four characters `1050`, and the client parses it using the type OID from the row description. A client can ask for binary instead, column by column (format code 1), which is faster for numbers, timestamps and arrays, but then it must know each type's binary layout.
- **Each value has its own length,** and `-1` (`FF FF FF FF`) means SQL `NULL`.
- **`ReadyForQuery` carries the transaction state:** `I` idle, `T` inside a transaction, `E` inside a failed transaction that must be rolled back.

### The extended query protocol

Prepared statements use the extended protocol, which separates the SQL from the values. The JDBC driver's `PreparedStatement` sent five messages in one write, and got six replies:

```text
+-----+---------------------+----------------------------------------------------------------------+
| Dir | Message             | Body                                                                 |
+-----+---------------------+----------------------------------------------------------------------+
| C>S | 'P' Parse           | S_1\0 SELECT ... WHERE id = $1\0, 1 parameter of type 1043 (varchar) |
| C>S | 'B' Bind            | portal "", statement S_1, 1 text parameter: 24 bytes, pay_8Kf2...    |
| C>S | 'D' Describe        | P\0: describe the portal's result columns                            |
| C>S | 'E' Execute         | portal "", no row limit                                              |
| C>S | 'S' Sync            | end of this batch: report errors and get ready                       |
| S>C | '1' ParseComplete   |                                                                      |
| S>C | '2' BindComplete    |                                                                      |
| S>C | 'T' RowDescription  | as above                                                             |
| S>C | 'D' DataRow         | as above                                                             |
| S>C | 'C' CommandComplete | SELECT 1                                                             |
| S>C | 'Z' ReadyForQuery   | I                                                                    |
+-----+---------------------+----------------------------------------------------------------------+
```

- **Parameters travel separately from the SQL,** each with its own length. A value can't change the statement, which is why this protocol makes SQL injection impossible for parameters.
- **Messages are pipelined.** The client sends Parse to Sync without waiting, and the server answers them all after `Sync`. If one fails, the server skips the rest until `Sync`.
- **A parsed statement is kept by name** (`S_1`) for the rest of the session, so the next call only sends Bind, Execute and Sync.

### Error handling

A query on a table that doesn't exist:

```text
C>S  Q  SELECT * FROM refunds\0
S>C  E  SERROR\0VERROR\0C42P01\0Mrelation "refunds" does not exist\0P15\0
         Fparse_relation.c\0L1498\0RparserOpenTable\0\0
S>C  Z  I
```

An `ErrorResponse` is a list of fields, each a one-letter code and a null-terminated string:

```text
+---------+-----------------------------------------+----------------------------+
| Field   | Value                                   | Meaning                    |
+---------+-----------------------------------------+----------------------------+
| S       | ERROR                                   | severity, translated       |
| V       | ERROR                                   | severity, never translated |
| C       | 42P01                                   | SQLSTATE: undefined_table  |
| M       | relation "refunds" does not exist       | message for people         |
| P       | 15                                      | position in the query      |
| F, L, R | parse_relation.c, 1498, parserOpenTable | where the server raised it |
+---------+-----------------------------------------+----------------------------+
```

The **SQLSTATE** (`42P01`) is what programs check: it's standard SQL, five characters, and its first two say the class (`42` is a syntax or access error, `23` an integrity violation such as a duplicate key, `40` a transaction rollback that's worth retrying). The `ReadyForQuery` that follows shows the connection is still usable: an `ERROR` ends the statement, while a `FATAL` ends the connection.

## Redis

Redis speaks RESP, the Redis Serialization Protocol. RESP2 has been the default since Redis 2.0; RESP3, added in Redis 6.0, has richer types and is chosen per connection.

### Message formatting and data encoding

RESP is text. Every value starts with one character that gives its type, and every line ends with `\r\n`:

```text
+------------+-------------------------------------+-----------------------------------------------+
| First byte | Type                                | Example from the capture                      |
+------------+-------------------------------------+-----------------------------------------------+
| *          | array: count, then that many values | *2\r\n$3\r\nGET\r\n$15\r\npayment:missing\r\n |
| $          | bulk string: length, then bytes     | $3\r\nEUR\r\n                                 |
| +          | simple string, no length            | +OK\r\n                                       |
| :          | integer                             | :2\r\n                                        |
| -          | error: a code, then a message       | -WRONGTYPE Operation against a key ...\r\n    |
| $-1        | null (RESP2)                        | $-1\r\n                                       |
+------------+-------------------------------------+-----------------------------------------------+
```

A command is an array of bulk strings: the command name, then its arguments. Bulk strings carry their length, so a value may contain `\r\n` or any binary data, and the receiver never has to scan for the end. `HSET` from the capture, and its reply (`:2`, two fields added):

```text
C>S  *6\r\n$4\r\nHSET\r\n$32\r\npayment:pay_8Kf2Qx7Lm4Np9Rs3Tv6W\r\n$8\r\ncurrency\r\n$3\r\nEUR\r\n
     $12\r\namount_minor\r\n$4\r\n1050\r\n
S>C  :2\r\n
C>S  *2\r\n$7\r\nHGETALL\r\n$32\r\npayment:pay_8Kf2Qx7Lm4Np9Rs3Tv6W\r\n
S>C  *4\r\n$8\r\ncurrency\r\n$3\r\nEUR\r\n$12\r\namount_minor\r\n$4\r\n1050\r\n
C>S  *3\r\n$6\r\nINCRBY\r\n$16\r\npayments:settled\r\n$1\r\n1\r\n
S>C  :1\r\n
C>S  *2\r\n$3\r\nGET\r\n$15\r\npayment:missing\r\n
S>C  $-1\r\n
```

Values have no types of their own: `1050` is stored and sent as the string `"1050"`, and `INCRBY` parses it. Replies come back in the order the commands were sent, so a client can pipeline many commands and match replies by position.

### Authentication

Authentication is an ordinary command, sent first on a new connection:

```text
C>S  *2\r\n$4\r\nAUTH\r\n$5\r\nwrong\r\n
S>C  -WRONGPASS invalid username-password pair or user is disabled.\r\n

C>S  *2\r\n$4\r\nAUTH\r\n$6\r\nsecret\r\n
S>C  +OK\r\n
```

Unlike PostgreSQL's SCRAM, **the password is sent as it is.** Anyone who can read the connection can read it, so Redis must run inside TLS on any network you don't control. Since Redis 6.0, `AUTH` also takes a user name, for ACL users with their own permissions; the one-argument form logs in as `default`.

### Error handling

An error is a line starting with `-`. By convention its first word is a code, in capitals, that a client can check:

```text
C>S  *2\r\n$3\r\nGET\r\n$32\r\npayment:pay_8Kf2Qx7Lm4Np9Rs3Tv6W\r\n
S>C  -WRONGTYPE Operation against a key holding the wrong kind of value\r\n
```

The key holds a hash, and `GET` only reads strings. Other common codes are `ERR` (generic), `NOAUTH` (not logged in), `MOVED` and `ASK` (in a cluster: the key lives on another node, whose address follows). The connection stays usable after an error.

### RESP3

A client switches to RESP3 with `HELLO 3`, which can log in at the same time. Jedis, asked for RESP3, sent:

```text
C>S  *5\r\n$5\r\nHELLO\r\n$1\r\n3\r\n$4\r\nAUTH\r\n$7\r\ndefault\r\n$6\r\nsecret\r\n
S>C  %7\r\n$6\r\nserver\r\n$5\r\nredis\r\n$7\r\nversion\r\n$5\r\n8.4.8\r\n$5\r\nproto\r\n:3\r\n
     $2\r\nid\r\n:14\r\n$4\r\nmode\r\n$10\r\nstandalone\r\n$4\r\nrole\r\n$6\r\nmaster\r\n
     $7\r\nmodules\r\n*5\r\n%4\r\n$4\r\nname\r\n$6\r\nsearch\r\n ... (4 more modules)
```

The reply is a map (`%7`: seven pairs) describing the server. The same commands now get more precise replies:

```text
C>S  *2\r\n$7\r\nHGETALL\r\n$32\r\npayment:pay_8Kf2Qx7Lm4Np9Rs3Tv6W\r\n
S>C  %2\r\n$8\r\ncurrency\r\n$3\r\nEUR\r\n$12\r\namount_minor\r\n$4\r\n1050\r\n
C>S  *2\r\n$3\r\nGET\r\n$15\r\npayment:missing\r\n
S>C  _\r\n
```

`HGETALL` returns a map (`%2`) instead of a flat array of four, and a missing key is a real null (`_`) instead of RESP2's `$-1`. RESP3's other types:

```text
+------------+---------------------------------------------------------------+
| First byte | Type (RESP3 only)                                             |
+------------+---------------------------------------------------------------+
| %          | map: count of pairs, then key, value, ...                     |
| _          | null                                                          |
| #          | boolean: #t or #f                                             |
| ,          | double                                                        |
| (          | big number                                                    |
| !          | bulk error: an error with a length, so it can hold any bytes  |
| =          | verbatim string, with a format such as txt or mkd             |
| ~          | set                                                           |
| >          | push: data the server sends unasked, such as pub/sub messages |
| |          | attribute: extra information attached to the next reply       |
+------------+---------------------------------------------------------------+
```

## MongoDB

MongoDB's wire protocol is binary, over TCP, and every message is a command document in **BSON** (Binary JSON). Since MongoDB 3.6 almost everything travels in one message type, `OP_MSG`.

### Message formatting

Every message starts with a 16-byte header:

```text
+--------+---------------+---------------------------------------------------------+
| Bytes  | Field         | Meaning                                                 |
+--------+---------------+---------------------------------------------------------+
| 0-3    | messageLength | int32, little-endian, counts the whole message          |
| 4-7    | requestID     | chosen by the sender                                    |
| 8-11   | responseTo    | in a reply: the requestID it answers                    |
| 12-15  | opCode        | 2013: OP_MSG                                            |
| 16-19  | flagBits      | OP_MSG flags, such as moreToCome                        |
| 20-end | sections      | kind 0: one BSON document; kind 1: a named list of them |
+--------+---------------+---------------------------------------------------------+
```

Two differences from the protocols above: the integers are **little-endian** (Postgres, Kafka and SSH use big-endian, "network byte order"), and replies are matched by id, like Kafka's correlation id: `responseTo` holds the `requestID` of the request.

The `insert` the Java driver sent for one payment, all 220 bytes:

```text
DC 00 00 00 13 00 00 00 00 00 00 00 DD 07 00 00
00 00 00 00 00 56 00 00 00 02 69 6E 73 65 72 74
00 09 00 00 00 70 61 79 6D 65 6E 74 73 00 08 6F
72 64 65 72 65 64 00 01 02 24 64 62 00 05 00 00
00 73 68 6F 70 00 03 6C 73 69 64 00 1E 00 00 00
05 69 64 00 10 00 00 00 04 42 0F 38 85 B5 B9 4F
4E B9 D3 BD BA 1E FD EB A0 00 00 01 70 00 00 00
64 6F 63 75 6D 65 6E 74 73 00 62 00 00 00 02 5F
69 64 00 19 00 00 00 70 61 79 5F 38 4B 66 32 51
78 37 4C 6D 34 4E 70 39 52 73 33 54 76 36 57 00
12 61 6D 6F 75 6E 74 4D 69 6E 6F 72 00 1A 04 00
00 00 00 00 00 02 63 75 72 72 65 6E 63 79 00 04
00 00 00 45 55 52 00 02 73 74 61 74 75 73 00 08
00 00 00 53 45 54 54 4C 45 44 00 00
```

```text
+------------------------------------------+--------------------------------------------+
| Bytes                                    | Meaning                                    |
+------------------------------------------+--------------------------------------------+
| DC 00 00 00                              | messageLength 220                          |
| 13 00 00 00                              | requestID 19                               |
| 00 00 00 00                              | responseTo 0: a request                    |
| DD 07 00 00                              | opCode 2013 (OP_MSG)                       |
| 00 00 00 00                              | flagBits 0                                 |
| 00                                       | section kind 0: the command                |
| 56 00 00 00                              |   BSON document, 86 bytes                  |
| 02 insert\0 09 00 00 00 payments\0       |   string "insert": "payments"              |
| 08 ordered\0 01                          |   boolean "ordered": true                  |
| 02 $db\0 05 00 00 00 shop\0              |   string "$db": "shop"                     |
| 03 lsid\0 1E 00 00 00 ...                |   document "lsid": the session id (a UUID) |
| 00                                       |   end of the document                      |
| 01                                       | section kind 1: a document sequence        |
| 70 00 00 00 documents\0                  |   112 bytes, named "documents"             |
| 62 00 00 00                              |   BSON document, 98 bytes                  |
| 02 _id\0 19 00 00 00 pay_...\0           |   string "_id" (25 bytes with the \0)      |
| 12 amountMinor\0 1A 04 00 00 00 00 00 00 |   int64 "amountMinor": 1050 (0x041A)       |
| 02 currency\0 04 00 00 00 EUR\0          |   string "currency": "EUR"                 |
| 02 status\0 08 00 00 00 SETTLED\0        |   string "status": "SETTLED"               |
| 00                                       |   end of the document                      |
+------------------------------------------+--------------------------------------------+
```

The command is one section and the documents to insert are another, so a large batch can be streamed without being nested inside the command. The server answered `{"n": 1, "ok": 1.0}`.

### Data encoding: BSON

A BSON document is its length, then its elements, then a `\0`. Each element is a type byte, the field name as a `\0`-terminated string, and the value:

```text
+-----------+------------------------------------+-----------+-------------------------+
| Type byte | BSON type                          | Type byte | BSON type               |
+-----------+------------------------------------+-----------+-------------------------+
| 01        | double                             | 08        | boolean                 |
| 02        | string (int32 length, UTF-8, \0)   | 09        | UTC datetime (int64 ms) |
| 03        | embedded document                  | 0A        | null                    |
| 04        | array (a document keyed 0, 1, ...) | 10        | int32                   |
| 05        | binary (with a subtype)            | 12        | int64                   |
| 07        | ObjectId (12 bytes)                | 13        | decimal128              |
+-----------+------------------------------------+-----------+-------------------------+
```

Like JSON, every document carries its field names (`amountMinor` is 11 bytes of the 98). Unlike JSON, values are typed and binary: `1050` is an 8-byte int64, and dates, binary data and decimals have types of their own. The lengths at the start of documents and strings let a reader skip a field without parsing it.

### Authentication

MongoDB uses **SCRAM-SHA-256**, the same mechanism as PostgreSQL, carried in commands: `saslStart` and `saslContinue`. The driver saved a round trip by putting the first step inside its opening handshake, as `speculativeAuthenticate`:

```text
C>S  isMaster + speculativeAuthenticate: {saslStart, mechanism: "SCRAM-SHA-256"}
       payload: n,,n=app,r=<client nonce>
S>C  hello reply + speculativeAuthenticate: {conversationId: 1, done: false}
       payload: r=<both nonces>,s=<salt>,i=15000
C>S  {saslContinue: 1, conversationId: 1, $db: "admin"}
       payload: c=biws,r=<both nonces>,p=<client proof>
S>C  {conversationId: 1, done: true, ok: 1.0}
       payload: v=vRN0n9me/EpbhOTpD+Zk8icOMB0UjQH2x+q5TlpxYGs=
```

The SCRAM messages are the same text as PostgreSQL's (here base64 in a BSON binary field), with more iterations: MongoDB's default is 15000, PostgreSQL's 4096. One difference: MongoDB's client puts the user name in the first message (`n=app`); PostgreSQL's sends `n=*`, because the user was already named in the startup message.

That opening handshake is the one place where drivers still use the legacy `OP_QUERY` message (opcode 2004), answered with `OP_REPLY` (opcode 1): the driver doesn't yet know the server's version. The reply says which protocol versions the server speaks (`minWireVersion` 0, `maxWireVersion` 25, which is MongoDB 8.0), and everything after it is `OP_MSG`. The handshake also describes the client, which the server logs:

```text
{"isMaster": 1, "helloOk": true,
 "client": {"application": {"name": "wire-demo"},
            "driver": {"name": "mongo-java-driver|sync", "version": "5.5.1"},
            "os": {...}, "platform": "..."}}
```

### Error handling

A reply has an `ok` field. A failed command has `ok: 0`, with a numeric `code` for programs and a `codeName` and `errmsg` for people. A wrong password:

```text
S>C  {"ok": 0.0, "errmsg": "Authentication failed.", "code": 18, "codeName": "AuthenticationFailed"}
```

Writes are different. Inserting the same payment again **succeeded as a command** (`ok: 1`), and the error is inside, one entry per document that failed:

```text
S>C  {"n": 0, "ok": 1.0,
      "writeErrors": [{"index": 0, "code": 11000,
                       "errmsg": "E11000 duplicate key error collection: shop.payments index: _id_
                                  dup key: { _id: \"pay_8Kf2Qx7Lm4Np9Rs3Tv6W\" }",
                       "keyPattern": {"_id": 1}, "keyValue": {"_id": "pay_8Kf2Qx7Lm4Np9Rs3Tv6W"}}]}
```

That's because one `insert` can carry thousands of documents: `n` says how many were written, and `index` says which document failed. A client must check both `ok` and `writeErrors`; the Java driver turns this into a `MongoWriteException` with code 11000.

## Kafka

Kafka's protocol is binary, over TCP. Every request starts with a size, an API key that says which request it is, an API version, and a **correlation id** that the broker copies into the response. Because replies are matched by id, a client can have several requests in flight on one connection. Before anything else, the client sends an `ApiVersions` request, and both sides use the highest version of each API they both support: here, Produce version 12.

The Produce request that carried the Avro event from [Confluent's wire format](avro-schema.md#confluents-wire-format), as the client sent it (200 bytes):

```text
+-----------------------+----------------------------------------------------+
| Bytes                 | Meaning                                            |
+-----------------------+----------------------------------------------------+
| 00 00 00 C4           | request size: 196 bytes follow                     |
| 00 00  00 0C          | api key 0 (Produce), api version 12                |
| 00 00 00 04           | correlation id 4: the response carries it back     |
| 00 09 77 69 72 65 ... | client id "wire-demo"                              |
| 00 01  00 00 75 30    | acks 1, timeout 30000 ms                           |
| 16 70 61 79 6D 65 ... | topic "payments.settled.avro", partition 0         |
| 89 01                 | records: 136 bytes, one record batch               |
| ... 02 ...            |   record batch: format v2 (magic byte 2)           |
| 84 DD 3F 5D           |   CRC-32C of the batch                             |
| 92 01 ... 84 01       |   record: length 73, key null, value length 66     |
| 00 00 00 00 01 ...    |   value: the Avro event in Confluent's wire format |
+-----------------------+----------------------------------------------------+
```

- **Data encoding** mixes fixed-width big-endian integers (the size, the API key, the timeout) with variable-length ones (lengths inside the record batch are zigzag varints, so a small number takes one byte).
- **The record batch is stored as is.** The broker checks the CRC-32C, assigns offsets and appends the batch to its log, without decoding the records. The value inside, 66 bytes of Confluent's wire format, is never looked at: Kafka moves bytes, and the serializers give them meaning.
- **Errors** come back as an int16 error code for each topic and partition in the response: 0 for none, others such as `UNKNOWN_TOPIC_OR_PARTITION` or `NOT_LEADER_OR_FOLLOWER`. Each code is documented as retriable or not, so a client knows whether to try again, for example after refreshing which broker leads the partition.
- **Authentication** uses SASL: a `SaslHandshake` request picks a mechanism (`PLAIN`, `SCRAM-SHA-256`, `SCRAM-SHA-512`, `OAUTHBEARER` or `GSSAPI`), and `SaslAuthenticate` requests carry its messages. TLS client certificates are the other option. The capture used neither.

### The value is opaque bytes

To the broker, a record's value is just a length-prefixed byte array. It never parses, validates or converts it. Fory binary, Avro, JSON, a JPEG: they're all stored and delivered byte for byte.

```text
length · attributes · timestamp delta · offset delta
key length   · key bytes          ← opaque bytes
value length · value bytes        ← opaque bytes: Fory, Avro, JSON… anything
header count · headers            ← optional name/bytes pairs
```

The producer's `Serializer` turns your object into those bytes, and the consumer's `Deserializer` turns them back. Kafka stores, replicates and serves them unchanged.

## SSH

SSH (Secure Shell, RFC 4253 and the RFCs around it) is different from every protocol above: **after a few messages, everything is encrypted**, including the login. A proxy in the middle sees only the start. That's the point of SSH, and the capture shows exactly where the readable part ends.

The capture is the Mac's own `ssh` client (OpenSSH 10.5) running `echo hello from the server` on an OpenSSH 9.7 server, logging in with an Ed25519 key:

```text
+-----+-------+---------------------------------------------------------+
| Dir | Bytes | Message                                                 |
+-----+-------+---------------------------------------------------------+
| C>S | 22    | SSH-2.0-OpenSSH_10.5\r\n                                |
| S>C | 21    | SSH-2.0-OpenSSH_9.7\r\n                                 |
| C>S | 1672  | KEXINIT (20): cookie and 10 algorithm lists             |
| S>C | 1120  | KEXINIT (20)                                            |
| C>S | 1208  | KEX_ECDH_INIT (30): the client's key shares, 1190 bytes |
| S>C | 1232  | KEX_ECDH_REPLY (31): host key, key shares, signature    |
| C>S | 16    | NEWKEYS (21): from here on, encrypted                   |
| S>C | 16    | NEWKEYS (21)                                            |
| C>S | 904   | encrypted: authentication, channel, command             |
| S>C | 2020  | encrypted: replies, output, exit status                 |
+-----+-------+---------------------------------------------------------+
```

### Message formatting

Both sides start by sending a version line, as text, at the same time: SSH is the one protocol here where the client doesn't speak first alone. After that, every message is a binary packet:

```text
+----------------+--------------------------+-----------------------------------------+
| Field          | Size                     | Meaning                                 |
+----------------+--------------------------+-----------------------------------------+
| packet_length  | uint32, big-endian       | bytes that follow, not counting the MAC |
| padding_length | 1 byte                   | number of padding bytes at the end      |
| payload        | length - padding - 1     | starts with a message type byte         |
| random padding | 4 to 255 bytes           | so lengths don't give away content      |
| MAC            | depends on the algorithm | integrity; none before keys are agreed  |
+----------------+--------------------------+-----------------------------------------+
```

Before the keys are agreed, packets are plain: `00 00 06 84 0B 14` is the client's first packet, 1668 bytes long, 11 bytes of padding, type 20 (KEXINIT). After `NEWKEYS`, even the length is encrypted with `chacha20-poly1305@openssh.com`, so the proxy can't tell where one packet ends.

### Negotiation and key exchange

Each side's `KEXINIT` lists, in order of preference, the algorithms it supports for each job. For each list, the first algorithm in the **client's** list that the server also supports wins:

```text
+--------------+----------------------------------+---------------------------------------+
| List         | Client's first choice            | Agreed                                |
+--------------+----------------------------------+---------------------------------------+
| key exchange | mlkem768x25519-sha256            | sntrup761x25519-sha512@openssh.com    |
| host key     | ssh-ed25519-cert-v01@openssh.com | ssh-ed25519                           |
| encryption   | chacha20-poly1305@openssh.com    | chacha20-poly1305@openssh.com         |
| MAC          | umac-64-etm@openssh.com          | none needed: the cipher authenticates |
| compression  | none                             | none                                  |
+--------------+----------------------------------+---------------------------------------+
```

- **The key exchange is post-quantum.** The agreed method combines Streamlined NTRU Prime (sntrup761), which is meant to resist quantum computers, with X25519, so it's at least as strong as either. The client's 1190 bytes of key shares are a 1158-byte sntrup761 public key and a 32-byte X25519 key. The client preferred ML-KEM, which OpenSSH added in 9.9, but the server is older.
- **The server proves who it is** by signing the exchange with its host key (`ssh-ed25519`). The client checks that key against `known_hosts`; this capture turned the check off, which is only safe for a throwaway container.
- **The lists carry more than algorithms.** `ext-info-c` asks for extension info, and `kex-strict-c-v00@openssh.com` turns on strict key exchange, OpenSSH's defence against the Terrapin attack (2023), which could delete messages from the start of the encrypted stream.
- **The 16-byte cookie** in each `KEXINIT` is random, so no two key exchanges are alike even between the same two machines.

### Authentication

Authentication happens **inside** the encrypted stream, so it's in those 904 bytes and can't be shown. In order, the client asks for the `ssh-userauth` service, then sends a `USERAUTH_REQUEST` naming the user and the `publickey` method, with a signature over the session id made with its private key. The private key never leaves the client, and because the signature covers this session's id, it can't be replayed on another connection. The server answers `USERAUTH_SUCCESS`, or `USERAUTH_FAILURE` with the methods that may still work (`publickey,password`, for example).

Then the client opens a **channel**, runs the command on it (`exec`), and gets the output as channel data and an `exit-status` message. One SSH connection can carry many channels at once: shells, commands, port forwards, file transfers.

### Error handling

SSH is the one protocol on this page that also handles **transmission errors** itself: every encrypted packet carries a MAC (here, Poly1305 inside the cipher), and a packet that fails the check ends the connection, because it means the bytes were changed. Application errors have their own messages: `DISCONNECT` with a reason code (such as `HOST_KEY_NOT_VERIFIABLE` or `PROTOCOL_ERROR`), `USERAUTH_FAILURE`, `CHANNEL_OPEN_FAILURE`, and a command's exit status.

## HTTP and Smithy's protocols

HTTP/1.1 is a text protocol: a request line, header lines, a blank line, then a body whose end is given by `Content-Length` or by chunked encoding ([HTTP on the wire](http.md) takes real requests and responses apart byte by byte). The four components are split between HTTP and the protocol on top of it:

- **Data encoding** is the body's wire format, which the Smithy protocol picks: JSON for `awsJson1_0` and `restJson1`, CBOR for `rpcv2Cbor`, a form and XML for `awsQuery`.
- **Message formatting** is partly HTTP's (method, path, headers) and partly the protocol's: `awsJson1_0` names the operation in an `X-Amz-Target` header; `restJson1` maps it to a method and a URL.
- **Errors** use HTTP status codes for the broad class (4xx the client's fault, 5xx the server's), and the body for the precise error: `__type` in `awsJson1_0`, `<ErrorResponse><Error><Code>` in `awsQuery`.
- **Authentication** is per request: SigV4 signs every request with a key derived from the secret, so like SCRAM the secret never crosses the wire, but unlike Postgres and Redis nothing is remembered between requests.

These are taken apart byte by byte, with real captures, in [HTTP, data formats and protocols](http-and-formats.md#one-real-request-taken-apart) and [One call through each protocol](protocol-flows.md).

### What a Smithy protocol must define

A Smithy protocol doesn't define all four components itself. Running on HTTP, it inherits some, and Smithy keeps authentication out of it on purpose:

| Component | Who defines it |
|---|---|
| **Data encoding** | **The protocol.** It picks the format (JSON, CBOR, XML, form) and settles what the format leaves open: timestamps as epoch seconds or strings, blobs as base64, `NaN` as a string, whether `@jsonName` applies, how `null` and default values are written. |
| **Message formatting** | **Split.** HTTP frames the message: header lines, a blank line, then `Content-Length` bytes or chunks. The protocol maps an operation onto that message: how the operation is named (`X-Amz-Target`, a path such as `/service/Weather/operation/GetForecast`, or an `@http` method and URI), where each input member goes, and which headers are required (`Content-Type`, `Smithy-Protocol`). |
| **Error handling** | **The protocol.** Which status codes mean failure, where the error's name is (`__type`, `X-Amzn-Errortype`, `<Code>`), and how the error shape is written. |
| **Authentication** | **Not the protocol.** Auth traits (`@sigv4`, `@httpBearerAuth`, `@httpApiKeyAuth`) sign the finished request, so one protocol works with any scheme ([Auth: beside the protocol](protocol-stack.md#auth-beside-the-protocol-not-inside-it)). |
| **Matching replies, session state** | **HTTP.** One response per request and no session, so there's nothing to add. |

That leaves three things every Smithy protocol must specify: the encoding rules, the [operation-to-HTTP mapping](#the-operation-to-http-mapping), and errors. In practice it pins down a few more:
- **Which traits it honours,** listed in its `@protocolDefinition(traits: [...])`. `restJson1` honours `@httpHeader`, `@httpQuery` and the other binding traits; `awsJson1_0` ignores them all. Every protocol's list is shown in [Smithy's protocol definitions](protocol-definitions.md).
- **Event streams,** if it supports them: how `@streaming` unions are framed (`application/vnd.amazon.eventstream` for the AWS protocols).
- **Compliance tests:** `@httpRequestTests` and `@httpResponseTests` cases that every implementation must pass. A protocol's description is prose, so the tests are what make it exact ([One test suite for every language](protocol-stack.md#one-test-suite-for-every-language)).

The further a protocol moves from plain HTTP request/response, the more of the table it has to define itself:
- **gRPC** adds its own framing (a 5-byte prefix on each message) and moves errors into HTTP/2 trailers ([gRPC on the wire](protobuf.md#grpc-on-the-wire)).
- **JSON-RPC 2.0** must match replies itself once it leaves HTTP for WebSockets or stdio, which is what its `"id"` is for ([Adding a protocol: JSON-RPC 2.0](json-rpc.md)).
- **MQTT** (`smithy.mqtt#mqttJson`) leaves HTTP entirely: operations map to topics, and there are no replies and no errors ([A Smithy protocol without HTTP: MQTT](#a-smithy-protocol-without-http-mqtt)).
- **A Smithy protocol over raw TCP** would have to define every row, the way PostgreSQL and Redis do.

### One protocol, many formats

Swapping the format doesn't have to mean a new protocol. In this repo's runtime, `rpcv2Json` and `rpcv2Cbor` are one class with a different codec plugged in ([Protocols.scala](../../modules/runtime/protocols/src/main/scala/smithy/scala/runtime/protocols/Protocols.scala)):

```scala
abstract class RpcV2Protocol(service: ServiceInfo, codec: TreeCodec, smithyProtocol: String) ...

final class RpcV2JsonProtocol(service: ServiceInfo)
    extends RpcV2Protocol(service, new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false)), "rpc-v2-json")

final class RpcV2CborProtocol(service: ServiceInfo) extends RpcV2Protocol(service, new CborCodec, "rpc-v2-cbor")
```

The path (`/service/X/operation/Y`), the `Smithy-Protocol` header, the success rule and the error envelope (`__type`) are all shared. Only three things change: the codec, the media type in `Content-Type`, and the header value. So `rpcv2Json` and `rpcv2Cbor` are one protocol with a format parameter.

The same holds outside Smithy. A wire protocol can carry many wire formats:
- **HTTP** carries any body; `Content-Type` names the format.
- **gRPC** usually carries Protobuf, but its codec can be swapped (`application/grpc+json` exists).
- **MQTT** and **Kafka** carry opaque bytes; the protocol never looks inside.
- **Confluent's wire format** is the same 5-byte header for Avro, JSON Schema and Protobuf messages ([Protobuf schemas and Confluent's wire format](protobuf-schema.md)).

It only works when the protocol was designed to keep the format separate, as RPC v2 was. Older protocols build the format into their rules: `restXml` needs an `<ErrorResponse>` envelope and XML namespaces that `restJson1` has no use for, so the two are separate protocols, not one protocol with two codecs.

### The operation-to-HTTP mapping

The operation-to-HTTP mapping is the set of rules that turns one operation call into one HTTP request, and the HTTP response back into the operation's output or error. A Smithy model only says *what* an operation is: a name, an input, an output and errors. HTTP needs a method, a path, headers and a body. The mapping answers:
1. **Which method?** `POST`, `GET`, `PUT`…
2. **Which path?**
3. **How does the server know which operation this is?**
4. **Where does each input member go?** The path, the query string, a header, or the body.
5. **Which headers are required?** `Content-Type`, protocol markers.
6. **On the way back:** which status code means success, and where each output member comes from.

Take one operation:

```smithy
operation GetForecast {
    input := {
        @required
        city: String

        units: Units

        requestId: String
    }
    output := { ... }
}
```

and the same call, `getForecast(city = "Oslo", units = METRIC, requestId = "abc")`, under three protocols.

**`awsJson1_0`**: fixed rules, and every operation looks alike.

```http
POST / HTTP/1.1
X-Amz-Target: Weather.GetForecast
Content-Type: application/x-amz-json-1.0

{"city":"Oslo","units":"METRIC","requestId":"abc"}
```

The method is always `POST` and the path is always `/`. The operation is named in a header, and every member goes in the JSON body.

**`rpcv2Json`**: also fixed rules, but the operation is in the path.

```http
POST /service/Weather/operation/GetForecast HTTP/1.1
Smithy-Protocol: rpc-v2-json
Content-Type: application/json

{"city":"Oslo","units":"METRIC","requestId":"abc"}
```

**`restJson1`**: the model chooses the mapping for each operation, with binding traits.

```smithy
@http(method: "GET", uri: "/forecasts/{city}")
operation GetForecast {
    input := {
        @required
        @httpLabel
        city: String // into the path

        @httpQuery("units")
        units: Units // into the query string

        @httpHeader("X-Request-Id")
        requestId: String // into a header
    }
    output := { ... }
}
```

```http
GET /forecasts/Oslo?units=METRIC HTTP/1.1
X-Request-Id: abc
```

The method is `GET`, the operation is identified by method + path, and the body is empty, because no member is left over for it.

| | `awsJson1_0` | `rpcv2Json` | `restJson1` |
|---|---|---|---|
| Method | always `POST` | always `POST` | from `@http` |
| Path | always `/` | `/service/{Service}/operation/{Operation}` | from `@http`, with `@httpLabel` members filled in |
| Which operation | `X-Amz-Target` header | the path | method + path |
| Input members | all in the JSON body | all in the JSON body | path, query, headers or body, by binding trait; the rest in the body |
| Where the rules live | in the protocol | in the protocol | in the model, one operation at a time |

So:
- **RPC protocols** (`awsJson1_0`, `rpcv2Json`) have the mapping built into the protocol: the same method, the same place for the operation name, and everything in the body. The model needs no extra traits.
- **REST protocols** (`restJson1`, `restXml`) have the mapping written into the model, one operation at a time, with `@http`, `@httpLabel`, `@httpQuery`, `@httpHeader` and `@httpPayload`.

Turning `"Oslo"` and `METRIC` into JSON text is a separate job, the codec's: the mapping only decides *where* each value goes. In this repo, the runtime's protocol classes do the mapping and `JsonCodec` does the encoding ([The protocol stack](protocol-stack.md)).

### A Smithy protocol without HTTP: MQTT

Smithy protocols don't have to use HTTP. `smithy-mqtt-traits` defines one for MQTT, the publish/subscribe protocol common in IoT: clients publish messages to named **topics** on a broker, and the broker delivers them to whoever subscribed. This is the whole model, `META-INF/smithy/smithy.api.mqtt.smithy` in `smithy-mqtt-traits-1.75.1.jar`:

```smithy
$version: "2.0"

namespace smithy.mqtt

@trait(selector: "service")
@protocolDefinition
structure mqttJson {}

@trait(
    selector: "operation :not(-[output]-> * > member)"
    conflicts: ["smithy.mqtt#subscribe"]
    breakingChanges: [
        {
            change: "any"
        }
    ]
)
@traitValidators(
    "MqttPublishInput.NoEventStreams": {
        selector: "-[input]-> structure > member :test(> union [trait|streaming])"
        message: "The input of `smithy.mqtt#publish` operations cannot contain event streams"
    }
    MqttUnsupportedErrors: {
        selector: ":test(-[error]->)"
        message: "Operations marked with the `smithy.mqtt#publish` trait do not support errors"
        severity: "DANGER"
    }
)
// Matches one or more characters that are not "#" or "+".
@pattern("^[^#+]+$")
string publish

@trait(
    selector: "operation :test(-[output]->)"
    conflicts: ["smithy.mqtt#publish"]
    breakingChanges: [
        {
            change: "any"
        }
    ]
)
@traitValidators(
    "MqttSubscribeInput.MissingTopicLabel": {
        selector: "-[input]-> structure > member :not([trait|smithy.mqtt#topicLabel])"
        message: """
            All input members of an operation marked with the `smithy.mqtt#subscribe` trait must be \
            marked with the `smithy.mqtt#topicLabel` trait."""
    }
    MqttUnsupportedErrors: {
        selector: ":test(-[error]->)"
        message: "Operations marked with the `smithy.mqtt#subscribe` trait do not support errors"
        severity: "DANGER"
    }
    "MqttSubscribeOutput.MissingEventStream": {
        selector: ":test(-[output]-> :not(> member > union [trait|streaming]))"
        message: "Subscribe operations must define an output event stream"
    }
    "MqttSubscribeOutput.EventHeaderNotSupported": {
        selector: "-[output]-> structure > member > union [trait|streaming] > member > structure > member [trait|eventHeader]"
        message: "The `@eventHeader` trait is not supported with subscribe operations."
        severity: "DANGER"
    }
    "MqttSubscribeOutput.NoInitialEvents": {
        selector: ":test(-[output]-> structure > member :not(> union [trait|streaming]))"
        message: "Operations marked with `smithy.mqtt#subscribe` do not support initial responses in their output streams."
    }
)
// Matches one or more characters that are not "#" or "+".
@pattern("^[^#+]+$")
string subscribe

@trait(selector: "member[trait|required] :test(> :test(string, byte, short, integer, long, boolean, timestamp))")
structure topicLabel {}
```

Two Java validators in the same jar check what a trait definition can't: `MqttTopicLabelValidator` checks that every `{label}` in a topic has a matching `@topicLabel` member, and `MqttTopicConflictValidator` checks that no two operations use conflicting topics.

| Trait | Applies to | Meaning | Rules enforced |
|---|---|---|---|
| `@mqttJson` | a service | The protocol trait: the service runs over MQTT, with JSON payloads. Its `@protocolDefinition` has no `traits` list. | none |
| `@publish("topic")` | an operation | Calling it publishes the input to the topic. | No output members, because a publish gets nothing back. No errors. No event stream in the input. Not combined with `@subscribe`. |
| `@subscribe("topic")` | an operation | Calling it subscribes to the topic; messages arrive as an output event stream. | The output must be an event stream, with no initial response and no `@eventHeader`. No errors. Every input member must be a `@topicLabel`. |
| `@topicLabel` | a required member of a simple type | Fills a `{label}` in the topic, as `@httpLabel` fills one in a path. | Must be required, and a simple type. |

Both topic traits have the pattern `^[^#+]+$`, which rules out MQTT's wildcards `#` and `+`: an operation names one concrete topic, not a filter.

A service using it:

```smithy
$version: "2"
namespace example.sensors

use smithy.mqtt#mqttJson
use smithy.mqtt#publish
use smithy.mqtt#subscribe
use smithy.mqtt#topicLabel

@mqttJson
service Sensors {
    operations: [SetSamplingInterval, WatchReadings]
}

@publish("sensors/{deviceId}/commands")
operation SetSamplingInterval {
    input := {
        @required
        @topicLabel
        deviceId: String

        @required
        seconds: Integer
    }
}

@subscribe("sensors/{deviceId}/readings")
operation WatchReadings {
    input := {
        @required
        @topicLabel
        deviceId: String
    }
    output := {
        readings: ReadingEvents
    }
}

@streaming
union ReadingEvents {
    reading: Reading
}

structure Reading {
    @required
    celsius: Double
}
```

The model is in this repo as [models/sensors/sensors.smithy](../../models/sensors/sensors.smithy), and [SensorsModelSpec](../../src/test/scala/SensorsModelSpec.scala) checks that it loads with no errors.

The two operations use different topics on purpose. `MqttTopicConflictValidator` requires operations that share a topic to share a payload. A publish's payload is its input structure, and a subscription's is its event-stream union, so one service can't both publish and subscribe on the same topic. A first draft that published readings to `sensors/{deviceId}/readings` and also subscribed to them was rejected with `MqttTopicConflict`. Devices publishing readings and an app watching them belong in two models: the devices' and the app's.

Against the [components of a wire protocol](#what-a-wire-protocol-is-made-of):
- **Data encoding:** JSON, as the trait's name says. The trait has no members, so the rules for the JSON are in Smithy's prose specification, not the model.
- **The operation mapping:** the topic, with `{labels}` filled from `@topicLabel` members. It does the job of `@http` and `@httpLabel`.
- **Errors:** none. The validators reject an `errors` list, because neither a publish nor a subscription has a reply that could carry one.
- **Matching replies:** none. A publish is a one-way notification, and a subscription is a stream.
- **Message formatting and authentication:** MQTT's and the broker's, much as JSON-RPC leaves them to its carrier ([Why JSON-RPC doesn't need HTTP](json-rpc.md#why-json-rpc-doesnt-need-http)).

Request/response is gone, and the trait definitions enforce it. In the terms of [RPC: how one service calls another](rpc.md#interprocess-communication-two-axes-first), `@publish` is a one-way notification and `@subscribe` is the receiving side of publish/subscribe.

## A protocol, not a product: other servers and clients

A wire protocol is a written agreement, not a piece of software. So the program at the other end doesn't have to be the original: a database that speaks PostgreSQL's protocol works with `psql`, every PostgreSQL driver and every ORM built on them, unchanged. Many products do exactly that to inherit an existing ecosystem of drivers and tools instead of asking everyone to adopt new ones.

| Protocol | Original server | Other servers that speak it | How they got there |
|---|---|---|---|
| MongoDB wire protocol (`OP_MSG`, BSON) | MongoDB | **Azure Cosmos DB for MongoDB**, Amazon DocumentDB, FerretDB | Reimplemented on a different engine: Cosmos DB's own storage, FerretDB on top of PostgreSQL |
| RESP (Redis) | Redis | **Valkey**, Dragonfly, KeyDB | Valkey is a fork of Redis 7.2.4, made in 2024 under the Linux Foundation after Redis changed its licence, so it inherits RESP as-is; Dragonfly is a reimplementation |
| PostgreSQL frontend/backend protocol | PostgreSQL | **CockroachDB**, **YugabyteDB**, **Amazon Aurora PostgreSQL** | Three different routes: CockroachDB is a new distributed engine written in Go; YugabyteDB reuses PostgreSQL's query layer on its own distributed storage; Aurora runs PostgreSQL itself on AWS's own storage layer |
| Kafka protocol | Apache Kafka | Redpanda, WarpStream, Azure Event Hubs (its Kafka endpoint) | Reimplemented: Redpanda in C++, WarpStream on object storage |
| HTTP with AWS's Smithy protocols (`awsJson1_0`, `restXml`, ...) | AWS | the [AWS Emulator](../aws-emulator/README.md), LocalStack, MinIO (the S3 API) | Reimplemented services that answer the same requests, so the AWS SDKs, and this repo's Scala clients, work against them unchanged |

Others speak PostgreSQL's protocol too, such as Materialize, RisingWave, QuestDB and CrateDB. When a new database wants instant access to drivers in every language, picking this protocol is the usual move.

It works in the other direction too: **every client is an independent implementation**. The PostgreSQL JDBC driver used for the captures on this page is pure Java and doesn't use the C library `libpq`. Jedis, the MongoDB Java driver and `kafka-clients` were each written from the protocol, as were their counterparts in Go, Rust, Python and Scala (Skunk, for example, speaks PostgreSQL's protocol directly). Nobody needs the server's code to write a client, only the spec.

### What is a Database Driver?

A driver is simply a client-side encoder/decoder library that:
1. Accepts an API call or query string in the host programming language.
2. Serializes that call into the database’s specific wire protocol specification.
3. Writes the bytes over a raw TCP socket.
4. Reads the response bytes from the socket, parses them according to the wire format, and returns native objects to your application.

Skunk is one. It's a client library that implements PostgreSQL's wire protocol itself, in pure Scala. All four steps in this definition happen inside Skunk.

How Skunk does each of the four steps:

```scala
import cats.effect.*
import skunk.*
import skunk.implicits.*
import skunk.codec.all.*

val session: Resource[IO, Session[IO]] =
  Session.single(host = "localhost", port = 5432, user = "app", database = "payments", password = Some("…"))

val byId: Query[String, (String, Long)] =
  sql"SELECT currency, amount_minor FROM payments WHERE id = $varchar".query(varchar ~ int8)
```

| Driver step | What Skunk does |
|---|---|
| 1. Accept a call in the host language | the `sql"…"` interpolator and `Query[String, (String, Long)]`: a typed Scala value, not a string |
| 2. Serialize into the wire protocol | encodes PostgreSQL's messages with scodec: `Parse` (with the parameter's type OID, from the `varchar` encoder), `Bind`, `Execute`, `Sync`, the [extended query protocol](#the-extended-query-protocol) |
| 3. Write the bytes to a TCP socket | an fs2 `Socket` on Cats Effect, non-blocking, optionally with TLS; it also runs the startup message and the [SCRAM-SHA-256](#authentication-scram-sha-256) login itself |
| 4. Read and parse the response | decodes `RowDescription` and `DataRow` messages, then turns each text value into Scala with the decoders: `varchar ~ int8` gives `(String, Long)` |

Because Skunk is the driver, it needs no JDBC driver: `skunk-core` is the whole dependency. On the JVM, "driver" usually means a JDBC driver, which for PostgreSQL is pgJDBC (`org.postgresql:postgresql`, class `org.postgresql.Driver`). Libraries built on JDBC need it underneath: Doobie, Hibernate, jOOQ, the HikariCP pool and Flyway's migrations all reach PostgreSQL through pgJDBC, which does the same four steps in Java.

**Speaking the protocol isn't the same as behaving the same.** The protocol guarantees that the bytes are understood, not what the server does with them:
- **Features can be missing.** Cosmos DB for MongoDB and DocumentDB each support a stated MongoDB API version, and not every command, operator or index type in it. CockroachDB accepts PostgreSQL's messages but not every PostgreSQL extension or SQL feature.
- **Semantics can differ.** CockroachDB's default isolation level is `SERIALIZABLE`, while PostgreSQL's is `READ COMMITTED`: the same transaction can succeed on one and be asked to retry on the other.
- **Forks drift.** Valkey and Redis matched exactly at the fork; each has added commands since that the other lacks.
- **The version a server reports matters.** Clients read it to decide which features to use: PostgreSQL's `server_version` parameter, MongoDB's `maxWireVersion` in the `hello` reply. A compatible server reports the version it imitates, so a driver can assume features that aren't really there.

So "compatible" is a claim to test, with your own queries against the real target, not one to take on trust. Smithy makes that testing systematic for its own protocols: the shared protocol test suite (`smithy-aws-protocol-tests`) gives every implementation, client or server, the same requests and expected bytes to check against ([One test suite for every language](protocol-stack.md#one-test-suite-for-every-language)).

## What they have in common

- **Every message says how long it is, or ends in a known way.** Postgres, MongoDB, Kafka and SSH put a length first; Redis gives lengths for bulk strings and ends lines with `\r\n`; HTTP ends headers with a blank line and gives the body's length. A receiver never guesses where a message ends.
- **Every message says what it is:** a type letter in Postgres, a type character in Redis, a command name in MongoDB, an API key in Kafka, a message number in SSH, a method and path in HTTP.
- **Errors carry a code for programs and a message for people:** `42P01`, `WRONGTYPE`, `11000`, error code 3, `404` with `ResourceNotFoundException`.
- **The protocol fixes the conversation, not just the bytes:** who speaks first (the client, in all but SSH, where both sides send their version line at once), what must come before what (authentication before queries), and how a reply is matched to its request.

## When the two sides disagree

"Speaking the same protocol" usually means agreeing on the *conversation*: send a query, get rows back; send a request, get a response. Parsing the other side's bytes needs agreement on details that the conversation doesn't settle:
- how big a message is;
- in what order the fields come;
- how each value is encoded;
- which version of the layout is in use;
- how a failure looks.

### 1. Message boundaries: where does a message end?

**Byte order of a length field.** The same four bytes give two different lengths:

```text
00 00 00 10    big-endian    →  16 bytes
               little-endian →  268,435,456 bytes
```

PostgreSQL and Kafka write lengths big-endian; MongoDB writes them little-endian. A client that reads a MongoDB header as big-endian waits for 268 MB that will never arrive.

**What the length counts.** Protocols disagree on whether the length includes itself:

| Protocol | The length field counts |
|---|---|
| PostgreSQL | itself + the body, but not the type byte |
| Kafka | everything after it, not itself |
| MongoDB | the whole message, header included |

A PostgreSQL `Query` for `SELECT 1`:

```text
51            'Q'
00 00 00 0D   length 13 = 4 (the length itself) + 9 ("SELECT 1" + NUL)
53 45 4C 45 43 54 20 31 00
```

A client that thinks the length excludes itself reads 13 bytes after the length field: the 9 real ones plus the first 4 bytes of the *next* message. From then on every message is parsed from the wrong offset, and the connection fails with garbage type letters. This is called a **desync**: one off-by-four error, and nothing after it can be read.

**Two ways to state the length at once.** HTTP/1.1 can mark the end of a body with `Content-Length` or with `Transfer-Encoding: chunked`. Here's a request with both:

```http
POST / HTTP/1.1
Host: example.com
Content-Length: 6
Transfer-Encoding: chunked

0

G
```

- A front proxy that trusts `Content-Length` forwards 6 bytes of body: `0\r\n\r\nG`.
- A back-end server that trusts chunked encoding sees the `0` chunk as the end of the body. The leftover `G` becomes the start of the *next* request on that connection, for example `GPOST /admin …`.

This is **HTTP request smuggling**, a real class of vulnerability. Both servers "speak HTTP/1.1", but they draw message boundaries differently. RFC 9112 now says that `Transfer-Encoding` wins and that such a message should be treated as an error. It's also exactly why a proxy has to parse the protocol the same way as the server behind it.

**Line endings.** SMTP ends a message body with `\r\n.\r\n`. In 2023, "SMTP smuggling" showed that some servers also accepted `\n.\n`. A sender could hide a second, forged email inside the first: the outbound server saw one message, and the receiving server saw two. Redis's RESP is similar: lines must end in `\r\n`, and a client that splits on `\n` alone reads `+OK\r\n` as `"OK\r"`, which isn't equal to `"OK"`.

### 2. Field order: who knows which value is which?

Avro binary has no field names. Values are written in schema order:

```text
schema v1: { amountCents: long, settledAt: long }
bytes:     B4 10  80 C4 8B EB F5 DE B0 06
```

A consumer decoding with a schema whose fields are swapped reads the timestamp as the amount and the amount as the timestamp. No error is raised, because both are longs, so the result is a wrong amount with nothing to catch it. That's the job of Confluent's schema id: it tells the reader the *writer's* exact field order.

### 3. Data types: how is a value encoded?

**Integers in Protobuf.** `int32` and `sint32` encode differently. `sint32` uses zigzag encoding so that negative numbers stay short:

| Value | Written as `sint32` | Read back as `int32` |
|---|---|---|
| 1 | `02` | **2** |
| -1 | `01` | **1** |

If the two sides have different `.proto` files, one saying `int32` and the other `sint32`, every number is silently wrong.

**Numbers in JSON.** The JSON text `9007199254740993` is a perfectly valid number. A JavaScript client parses it into a double, which can't hold it, and gets `9007199254740992`. Twitter hit this with tweet ids and added a string copy (`id_str`) to every response. Smithy protocols have the same issue with `long` and `bigInteger`, which is one reason codecs need protocol-specific rules.

**Timestamps.** `1700000000` is a valid timestamp in epoch seconds: 14 November 2023. Read as milliseconds, it's 20 January 1970. Going the other way, `1700000000000` milliseconds read as seconds lands tens of thousands of years in the future. Smithy's `@timestampFormat` and each protocol's default (epoch seconds for `awsJson1_0`, for example) exist to pin this down.

**Text.** `Zürich` is `5A C3 BC 72 69 63 68` in UTF-8. A side that assumes Latin-1 reads it as `ZÃ¼rich`. PostgreSQL makes the client and server agree on `client_encoding` at connection start for exactly this reason.

### 4. Versioning signals: which layout is this?

Every Kafka request header carries an API key and an **API version**, and a `Produce` request at version 3 has a different layout from one at version 9: different fields, and compact encodings with varints instead of fixed-width lengths. A client that sends the version 9 layout labelled as version 3 gets misparsed by the broker. That's why clients start with an `ApiVersions` request, to agree on a version the broker supports before sending anything else. PostgreSQL's startup message carries a protocol version (`3.0`, now `3.2`) for the same reason, and Confluent's magic byte `0x00` reserves room for a future layout.

### 5. Error handling: how does a failure look?

- **JSON-RPC 2.0 over HTTP** usually returns errors with HTTP status `200` and an `"error"` object in the body. A generic HTTP client that only checks the status code treats every failure as success.
- **gRPC** does the same: HTTP `200`, with the real result in the `grpc-status` trailer. A client or proxy that ignores trailers can't tell success from failure.
- **`awsJson1_0`** names the error in `__type` or the `X-Amzn-Errortype` header, and sometimes adds a namespace prefix and a `:URL` suffix (`aws.sqs#QueueDoesNotExist:http://…`). A client that matches the raw string against `QueueDoesNotExist` misses it and reports an unknown error. This repo's runtime strips both.

### The common thread

None of these failures comes from disagreeing about *what* is being said: both sides agree a query, a produce request or an error is being sent. They come from disagreeing about *how the bytes say it*. A protocol specification is only as good as its precision on exactly these points, which is why the serious ones are so pedantic:
- PostgreSQL's "Message Formats" chapter lists every byte;
- RFC 9112 spends pages on body length;
- Smithy backs its protocols with `@httpRequestTests` and `@httpResponseTests`, so every implementation is checked against the same exact bytes, not against its reading of the prose ([One test suite for every language](protocol-stack.md#one-test-suite-for-every-language)).

## Further reading

- [PostgreSQL: frontend/backend protocol](https://www.postgresql.org/docs/current/protocol.html), especially "Message Formats" and "SASL Authentication"
- [Redis serialization protocol specification](https://redis.io/docs/latest/develop/reference/protocol-spec/)
- [MongoDB wire protocol](https://www.mongodb.com/docs/manual/reference/mongodb-wire-protocol/) and the [BSON specification](https://bsonspec.org/spec.html)
- [Kafka protocol guide](https://kafka.apache.org/protocol)
- [RFC 4253: the SSH transport layer](https://www.rfc-editor.org/rfc/rfc4253), [RFC 4252: SSH authentication](https://www.rfc-editor.org/rfc/rfc4252), [RFC 4254: SSH connections and channels](https://www.rfc-editor.org/rfc/rfc4254)
- [RFC 7677: SCRAM-SHA-256](https://www.rfc-editor.org/rfc/rfc7677), [RFC 9112: HTTP/1.1](https://www.rfc-editor.org/rfc/rfc9112)
- [HTTP, data formats and protocols](http-and-formats.md), [Protobuf schemas and Confluent's wire format](protobuf-schema.md)
