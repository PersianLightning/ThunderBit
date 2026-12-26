# ThunderBit Privacy Notice

This Privacy Notice describes the privacy practices applicable to your use of the **ThunderBit** Android application (the "App"), maintained by **Ali2k** ([github.com/Ali2kCom](https://github.com/Ali2kCom)) under **PersianLightning** ([thunderbit.persianlightning.com](https://thunderbit.persianlightning.com)).

## 1. Zero Telemetry & Zero Tracking

ThunderBit is a self-custodial, open-source Bitcoin Lightning node remote control. The maintainer (**Ali2k**) and **PersianLightning** do **not** collect, store, transmit, or share personal data, analytics, crash telemetry, or tracking identifiers. There are no ads, third-party analytics SDKs, or user accounts.

## 2. Network Connections You Control

- **Your Lightning Node**: ThunderBit connects directly to the node(s) you configure (Core Lightning gRPC, LND gRPC, LndHub, or Nostr Wallet Connect). All credentials and certificates are stored locally on your device in encrypted storage.
- **Optional CLN REST (`clnrest`) & Rune**: If you optionally configure a `CLN REST URL` and `Rune` for Core Lightning TEOS watchtower management, ThunderBit sends RPC requests exclusively to your configured endpoint and never transmits your Rune to any third party.
- **Explorer, Exchange Rates & Fee Estimation**: By default, ThunderBit queries `https://mempool.guide` for block explorer links, fiat exchange rates, and fee estimates. You can switch fee estimation to your node's **Internal** estimator or configure any **Custom** self-hosted Mempool instance in Advanced Settings.
- **Tor & VPN Support**: ThunderBit includes built-in Tor support (with automatic `.onion` routing) and optional VPN automation so you can route traffic privately.

## 3. Third-Party Distribution

If you install ThunderBit from F-Droid, GitHub, or another distribution channel, that platform's own privacy practices apply to your download.

## 4. Contact

For privacy or security questions, open an issue or review documentation at [https://thunderbit.persianlightning.com](https://thunderbit.persianlightning.com) or [https://github.com/PersianLightning/ThunderBit/issues](https://github.com/PersianLightning/ThunderBit/issues).
