# rwamp-interop-tests — Architecture

The module is a test-only harness with no production surface. Its two
cells connect the lego-flow WAMP client surface to (a) the RWAMP
extended router in-process and (b) two crossbar router processes.

```mermaid
graph LR
    subgraph InProcess[In-process cell — interop-inprocess]
        C1[Caller instance<br/>realm1] --> E1[WampEndpoint]
        C2[Callee instance<br/>realm2] --> E2[WampEndpoint]
        E1 --> RT[RWAMP extended router<br/>+ session/statistics/reroute features]
        E2 --> RT
        E1 -. reroute option .-> RD[ReroutingDealer]
        RD --> RL2[realm2 Broker/Dealer]
    end
    subgraph Crossbar[Crossbar cell — interop-wamp]
        P1[clients: caller/callee/<br/>publisher/subscriber] -->|ws://…:8081/ws| X1[crossbar instance 1<br/>realm1]
        P2[clients per role] -->|ws://…:8082/ws| X2[crossbar instance 2<br/>realm2]
    end
```

## The endpoint harness (`WampEndpoint`)

One `WampEndpoint` is one WAMP client session of the in-process cell. It
wires a lego-flow role instance (`Caller`/`Callee`/`Publisher`/
`Subscriber` constructed on the endpoint's client-side transport) to the
router the way the production WebSocket adapter does:

- **Session establishment** mirrors the HELLO exchange: `realm.addSession`
  (WELCOME) + `router.sessionJoined` (the `wamp.session.on_join` meta
  event), so every endpoint counts toward `wamp.session.count`.
- **Client pump** (vthread): feeds the role instance from the client-side
  transport; idles until `onClientMessage` is wired (the instance needs
  the transport first, the handler needs the instance — the wiring order
  is instance → handler → role call).
- **Server dispatch** (vthread): the RWAMP endpoint for the session —
  `Register`/`Unregister`/`Yield` → the realm's Dealer; `Subscribe`/
  `Unsubscribe`/`Publish` → the realm's Broker; `Call` → the shared router
  for `wamp.*` meta procedures, the `ReroutingDealer` (off-loop vthread —
  the forward blocks up to its 10 s budget) for CALLs carrying the
  `reroute` option, else the realm's Dealer; `Goodbye` → session leave.

## Observed boundary: session IDs are per-realm

Each `Realm` keeps its own session-ID counter; the shared router's meta
session view is a single map keyed by session ID. Across realms the IDs
collide (both realms start at 1), so the router meta surface
(`wamp.session.count`/`list`/`get`, kill targeting) is verified in the
**single-realm** topology in `InProcessWampInteropTest` — the canonical
deployment shape of the extended router — while the multi-realm tests
cover baseline traffic, reroute, and isolation. This is an upstream
`WampRouter` design property, documented here as the cell's operating
boundary (see [COMPATIBILITY.md](../COMPATIBILITY.md)).

## The crossbar client (`WampWebSocketClient`)

A local copy of lego-flow's interop WAMP client (the InMemoryTransport
invariant applied to interop helpers). Notable properties retained from
the reference:

- **Single handler slot** — `onMessage` replaces the handler in place;
  `connect()` leaves its WELCOME handler in the slot, so every request/ack
  pair must attach its listener BEFORE sending the request (the
  stale-handler dispatch race).
- **30 s positive-path budgets** (D-38 scale) on the handshake and every
  receive latch; a non-blocking `send` whose failure is surfaced by a
  handler (awaiting the write stage would deadlock — YIELD sends from the
  listener thread).
- **YIELD, not RESULT** — the callee answers the INVOCATION with a YIELD
  carrying the INVOCATION's request ID; the DEALER maps it back to the
  CALL's request ID (crossbar enforces this — an inbound RESULT aborts the
  session).

## The two-instance crossbar topology

Two separate `crossbario/crossbar` processes, each mounting its own
per-realm config (realm1 :8081, realm2 :8082) onto
`/node/.crossbar/config.json`. WAMP v2 has no inter-router fabric — the
isolation test asserts exactly that: a registration on instance 1 ends in
an ERROR for a caller on instance 2, and a publish on instance 2 never
reaches a subscriber on instance 1 (quiet window). Cross-instance
forwarding is provided by RWAMP's `reroute` path, which is verified in the
in-process cell (see [COMPATIBILITY.md](../COMPATIBILITY.md)).

Reference-implementation notes pinned by the local run:

- The image's `crossbar start --cbdir /node/.crossbar` loads
  `config.json` (version-2 node config) and ignores `crossbar.yml`; the
  stock image bundles a default `config.json` (realm "realm1") that
  shadows a mounted file unless the mount targets `config.json`.
- The pinned reference sends the no-such-procedure error URI in
  underscore form (`wamp.error.no_such_procedure`) — the spec text's
  `wamp.error.noSuchProcedure` under a different naming convention.
