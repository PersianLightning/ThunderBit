# ThunderBit

**Take your Bitcoin Lightning node with you.**

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![GitHub Release](https://badgen.net/github/release/PersianLightning/ThunderBit/?color=yellow)](https://github.com/PersianLightning/ThunderBit/releases/latest)
[![Website](https://img.shields.io/badge/Website-thunderbit.persianlightning.com-orange.svg)](https://thunderbit.persianlightning.com)

ThunderBit puts your Lightning node right in your pocket—letting you send and receive payments, manage channels and liquidity, and keep an eye on your watchtowers on the **Bitcoin BLAKE2b (XBT)** network, wherever you go.

ThunderBit is **not a standalone wallet**. It is an open-source, self-custodial, native Android remote control that connects directly to your own **Core Lightning (CLN)** or **LND** node (as well as Nostr Wallet Connect and LndHub) with privacy first and zero telemetry. Built on the proven lineage of [BitBanana](https://github.com/michaelWuensch/BitBanana) and Zap Android, ThunderBit adds native XBT support and first-class tools tailored for Core Lightning node operators.

### Quick Links

- **Website**: [thunderbit.persianlightning.com](https://thunderbit.persianlightning.com)
- **Download & Verification**: [thunderbit.persianlightning.com/download/](https://thunderbit.persianlightning.com/download/)
- **Setup & TEOS Guide**: [thunderbit.persianlightning.com/help/](https://thunderbit.persianlightning.com/help/)
- **Privacy Policy**: [thunderbit.persianlightning.com/privacy/](https://thunderbit.persianlightning.com/privacy/)
- **Donate**: [thunderbit.persianlightning.com/donate/](https://thunderbit.persianlightning.com/donate/)

## Key Highlights

- **Native XBT / mXBT & `mempool.guide` Integration**: First-class selectable `XBT` and `mXBT` display units (alongside `BTC`, `mBTC`, `bit`, and `sat`) with accurate fractional fiat conversion, pre-configured with `https://mempool.guide` as the sole default provider for block explorer, exchange rates, and fee estimation—plus full support for custom self-hosted instances.
- **CLN TEOS Watchtowers**: Manage TEOS `watchtower-plugin` towers directly in-app via an optional per-node `CLN REST URL` (`clnrest`) and least-privilege `Rune` (`listtowers`, `gettowerinfo`, `registertower`, `pingtower`, `retrytower`, and `abandontower`) over clearnet or Tor `.onion`.
- **Node-Native CLN Fee Estimation**: Query your own Core Lightning node's internal `feerates` (`PERKB`) RPC for on-chain fee estimation without relying on external fee APIs.
- **Built-in Tor & Zero Telemetry**: 100% self-custodial with built-in Tor support, direct node connections, and zero analytics or tracking by default ([PRIVACY.md](PRIVACY.md)).
- **NodeX L2L Liquidity Integration**: Direct access to [NodeX (L2L)](https://nodex.kilombino.com/l2l) from channel help for Lightning liquidity swaps.
- **Reproducible Builds & Signed Releases**: Deterministic APK builds via [`reproducible-builds/Dockerfile`](reproducible-builds/Dockerfile) with zero proprietary dependencies, `dependenciesInfo` disabled, and GPG-signed releases.

## Core Features

- **Multi-Backend Support**: Core Lightning (gRPC + optional `clnrest` for TEOS, with BOLT12 offer resilience so an undecodable offer never blocks wallet load), LND (gRPC), Nostr Wallet Connect, and LndHub.
- **Node & Channel Management**: Manage multiple nodes, peers, channels, routing policies, routing summaries, UTXOs (Coin Control), watchtowers, and BOLT12 offers.
- **Everyday Payments**: On-chain & Lightning send/receive, Lightning Addresses, LNURL (pay, withdraw, auth, channel), Keysend, NFC, transaction filters, and custom labels.
- **Security & Privacy**: Built-in Tor, VPN automation, PIN/password lock, emergency PIN/password, Stealth Mode, screen-recording protection, and encrypted backups.
- **Multi-Language & RTL**: Full right-to-left (RTL) support including Persian (`fa`) and Arabic.

## Download & Verification

- **GitHub Releases (Primary)**: Download the latest signed APK and `.asc` signature from [GitHub Releases](https://github.com/PersianLightning/ThunderBit/releases) (see also the [Download & Verification page](https://thunderbit.persianlightning.com/download/)).
- **F-Droid**: Submission in progress (coming soon).

### Verify the GPG Signature

Official release APKs are signed with the following GPG key:

- **Fingerprint**: `69049DA057C765FA976D9D21268E392ACA980B76`
- **Public Key**: [keys.openpgp.org](https://keys.openpgp.org/vks/v1/by-fingerprint/69049DA057C765FA976D9D21268E392ACA980B76)

```bash
# 1. Import the release signing key (one-time setup)
curl -fsSL https://keys.openpgp.org/vks/v1/by-fingerprint/69049DA057C765FA976D9D21268E392ACA980B76 | gpg --import

# 2. Confirm the fingerprint matches 69049DA057C765FA976D9D21268E392ACA980B76
gpg --fingerprint 69049DA057C765FA976D9D21268E392ACA980B76

# 3. Verify the APK against its detached signature (replace version as needed)
gpg --verify thunderbit-0.9.1-release.apk.asc thunderbit-0.9.1-release.apk
```

### Reproducible Builds

Don't trust, verify: ThunderBit is built for deterministic, verifiable APK builds using [`reproducible-builds/Dockerfile`](reproducible-builds/Dockerfile). You can compile the release from source and verify it matches the published APK byte-for-byte by following [docs/REPRODUCE_GITHUB.md](docs/REPRODUCE_GITHUB.md) (see also [docs/REPRODUCE.md](docs/REPRODUCE.md)).

## Help & Community

- **Setup & TEOS Guide**: [thunderbit.persianlightning.com/help/](https://thunderbit.persianlightning.com/help/)
- **Bug Reports & Issues**: [github.com/PersianLightning/ThunderBit/issues](https://github.com/PersianLightning/ThunderBit/issues)
- **Privacy Notice**: [PRIVACY.md](PRIVACY.md) · [Online Policy](https://thunderbit.persianlightning.com/privacy/)
- **Support ThunderBit**: [thunderbit.persianlightning.com/donate/](https://thunderbit.persianlightning.com/donate/)

## License & Attribution

ThunderBit is maintained by **Ali2k** under **PersianLightning** and released under the [MIT License](LICENSE).

ThunderBit is a fork of upstream [BitBanana](https://github.com/michaelWuensch/BitBanana) (© 2019–present Michael Wuensch), which itself forked from Zap Android (© 2019–present Jack Mallers). All upstream MIT attribution and copyright notices are preserved in [LICENSE](LICENSE).
