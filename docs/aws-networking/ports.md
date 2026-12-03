# Ports and sockets

An IP address gets a packet to the right machine. A port gets it to the right program on that machine.

## What ports are for

One machine runs many network programs at once: PostgreSQL, Redis, an SSH server, your browser. They all share the machine's IP addresses. When a packet arrives, the operating system needs to know which program it's for, and the destination port in the TCP or UDP header tells it.

A port is just a 16-bit number, 0 to 65535. Servers listen on well-known ones so clients know where to find them: 5432 for PostgreSQL, 6379 for Redis, 27017 for MongoDB, 9092 for Kafka, 22 for SSH and 443 for HTTPS ([Wire protocols](../smithy/wire-protocols.md) shows what each of them sends once connected). That's also why [security group](vpc.md#security-groups) rules are written per port: allowing port 5432 means allowing PostgreSQL.

## Ports belong to sockets

Strictly, a port isn't per process: a port belongs to a **socket**, and a process owns sockets.
- When a server calls `bind(ip, port)`, the kernel records that this socket owns that address and port for that protocol.
- One process can own many ports. A server might listen on 80 and 443, plus an admin port.
- A socket can also be shared by several processes. A pre-fork server opens the listening socket once, then forks workers that all accept from it.

## A socket is a kernel object; a process holds a file descriptor

A socket can be shared because it lives in the kernel, not inside the process. A process only holds a reference to it.

When a program calls `socket()`, the kernel creates the socket: its address and port, its queue of waiting connections, its buffers. The program gets back a **file descriptor**, a small integer such as `3`. That number is an index into the process's table of open files, and the table entry points to the kernel's socket object.

## fork() copies the descriptors

`fork()` creates a child process with a copy of the parent's descriptor table. The child's fd `3` points to the **same** kernel socket as the parent's fd `3`, not to a copy of it.

A pre-fork server uses that like this:
1. The parent calls `socket()`, `bind(port 8080)` and `listen()`. The port is now taken, once.
2. The parent calls `fork()` N times. Every worker inherits fd `3`, which is the one listening socket.
3. Every worker calls `accept(3)` in a loop. When a client connects, the kernel hands the connection to **one** of the waiting workers.
4. `accept()` returns a **new** socket for that one connection, and it belongs only to the worker that accepted it. Only the listening socket is shared.

A Python run on macOS that does exactly this, with three forked workers and three client connections:

```python
import os, socket, time

srv = socket.socket(); srv.bind(("127.0.0.1", 8080)); srv.listen()
print(f"parent {os.getpid()}: listening socket is fd {srv.fileno()}")
kids = []
for _ in range(3):
    pid = os.fork()
    if pid == 0:  # child: same fd number, same kernel socket
        conn, peer = srv.accept()
        conn.sendall(f"accepted by worker {os.getpid()} on inherited fd {srv.fileno()}".encode())
        conn.close(); os._exit(0)
    kids.append(pid)
time.sleep(0.3)
for _ in range(3):
    c = socket.create_connection(("127.0.0.1", 8080)); print(c.recv(200).decode()); c.close()
for k in kids: os.waitpid(k, 0)
```

```text
parent 66357: listening socket is fd 3
accepted by worker 66358 on inherited fd 3
accepted by worker 66359 on inherited fd 3
accepted by worker 66360 on inherited fd 3
```

Three processes accepted on one socket and one port, with no `Address already in use`, because there was only ever one `bind()`. Apache's prefork mode, Gunicorn, PHP-FPM and nginx's workers all work this way.

## One socket, two descriptors in one process

One process can have two file descriptors that point to the same socket. What it can't do is create two sockets on the same address and port.

`dup()` (and `dup2()`) copies a descriptor inside the same process: the new number points to the same kernel socket.

```python
import os, socket

srv = socket.socket(); srv.bind(("127.0.0.1", 8080)); srv.listen()
fd2 = os.dup(srv.fileno())
print("original fd", srv.fileno(), "-> duplicate fd", fd2)
other = socket.socket(fileno=fd2)
print("fd", srv.fileno(), srv.getsockname(), "| fd", fd2, other.getsockname())
c = socket.create_connection(("127.0.0.1", 8080))
conn, _ = other.accept()  # accept through the duplicate
print("accepted through fd", fd2, "a connection that was queued on the one socket")
srv.close(); print("closed fd 3; fd", fd2, "still listening:", other.getsockname())
socket.create_connection(("127.0.0.1", 8080)).close(); print("new connect still works")
```

```text
original fd 3 -> duplicate fd 4
fd 3 ('127.0.0.1', 8080) | fd 4 ('127.0.0.1', 8080)
accepted through fd 4 a connection that was queued on the one socket
closed fd 3; fd 4 still listening: ('127.0.0.1', 8080)
new connect still works
```

Fds 3 and 4 are two names for one socket, and a connection can be accepted through either. Closing fd 3 doesn't close the socket, because fd 4 still refers to it. The kernel closes a socket only when its last descriptor closes, in any process: the same reference counting that makes sharing across `fork()` work.

Where this shows up:
- **Shell redirection:** `2>&1` is `dup2(1, 2)`, which makes stderr another name for whatever stdout points to.
- **A socket as a child's stdin and stdout:** inetd and `ssh` connect a program's fds 0 and 1 to a network socket this way.
- **Receiving a socket over a Unix socket** (`SCM_RIGHTS`) that the process already holds: it gets a new descriptor number for the same socket.

What a process can't do twice is `bind()` a second, separate socket to an address and port that's already taken: that fails with `Address already in use`. The rule is about sockets, not processes, so it applies the same within one process as across two. The exceptions are `SO_REUSEPORT`, a different protocol (TCP and UDP ports are separate), or a different IP address.

Back to [AWS VPC networking](vpc.md).
