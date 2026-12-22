package app.michaelwuensch.bitbanana.listViews.watchtowers;

import android.content.Intent;

import java.util.Locale;

import app.michaelwuensch.bitbanana.R;
import app.michaelwuensch.bitbanana.backendConfigs.BackendConfig;
import app.michaelwuensch.bitbanana.backendConfigs.BackendConfigsManager;
import app.michaelwuensch.bitbanana.backends.BackendManager;
import app.michaelwuensch.bitbanana.baseClasses.BaseScannerActivity;
import app.michaelwuensch.bitbanana.models.LightningNodeUri;
import app.michaelwuensch.bitbanana.util.ClipBoardUtil;
import app.michaelwuensch.bitbanana.util.HelpDialogUtil;
import app.michaelwuensch.bitbanana.util.HexUtil;
import app.michaelwuensch.bitbanana.util.LightningNodeUriParser;
import app.michaelwuensch.bitbanana.util.RefConstants;

public class ScanWatchtowerActivity extends BaseScannerActivity {

    public static final String EXTRA_NODE_URI = "EXTRA_NODE_URI";
    private static final String LOG_TAG = ScanWatchtowerActivity.class.getSimpleName();
    private static final int PUBKEY_HEX_LENGTH = 66;

    @Override
    public void onButtonPasteClick() {
        super.onButtonPasteClick();

        String clipboardContent = ClipBoardUtil.getPrimaryContent(getApplicationContext(), false);
        if (clipboardContent != null)
            processWatchtowerData(clipboardContent);
        else
            showError(getResources().getString(R.string.error_emptyClipboardConnect), RefConstants.ERROR_DURATION_SHORT);
    }

    @Override
    public void onButtonInstructionsHelpClick() {
        if (BackendManager.getCurrentBackendType() == BackendConfig.BackendType.CORE_LIGHTNING_GRPC) {
            HelpDialogUtil.showDialog(ScanWatchtowerActivity.this, R.string.help_dialog_scan_watchtower_teos);
        } else {
            HelpDialogUtil.showDialog(ScanWatchtowerActivity.this, R.string.help_dialog_scan_watchtower);
        }
    }

    @Override
    public void handleCameraResult(String result) {
        super.handleCameraResult(result);

        processWatchtowerData(result);
    }

    private void processWatchtowerData(String rawData) {
        if (BackendManager.getCurrentBackendType() == BackendConfig.BackendType.CORE_LIGHTNING_GRPC) {
            LightningNodeUri nodeUri = parseTeosWatchtowerUri(rawData);
            if (nodeUri == null || !nodeUri.hasHost()) {
                showError(getString(R.string.error_provided_data_invalid) + "\n\n" + getString(R.string.error_invalid_teos_watchtower_connection_data), 6000);
            } else {
                finishWithNode(nodeUri);
            }
            return;
        }

        LightningNodeUri nodeUri = LightningNodeUriParser.parseNodeUri(rawData);
        if (nodeUri == null || !(nodeUri.hasHost() && nodeUri.hasPort()))
            showError(getString(R.string.error_provided_data_invalid) + "\n\n" + getString(R.string.error_invalid_watchtower_connection_data), 6000);
        else
            finishWithNode(nodeUri);
    }

    static LightningNodeUri parseTeosWatchtowerUri(String rawData) {
        if (rawData == null) {
            return null;
        }
        String trimmed = rawData.trim();
        int atIndex = trimmed.indexOf('@');
        if (atIndex != PUBKEY_HEX_LENGTH || trimmed.indexOf('@', atIndex + 1) != -1) {
            return null;
        }

        String pubKey = trimmed.substring(0, atIndex);
        if (!HexUtil.isHex(pubKey)) {
            return null;
        }

        String addrPart = trimmed.substring(atIndex + 1).trim();
        String lower = addrPart.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://")) {
            addrPart = addrPart.substring("http://".length());
        } else if (lower.startsWith("https://")) {
            addrPart = addrPart.substring("https://".length());
        }
        while (addrPart.endsWith("/")) {
            addrPart = addrPart.substring(0, addrPart.length() - 1);
        }
        if (addrPart.isEmpty()) {
            return null;
        }

        String host;
        Integer port = null;
        if (addrPart.startsWith("[")) {
            int closeBracket = addrPart.indexOf(']');
            if (closeBracket <= 1) {
                return null;
            }
            host = addrPart.substring(0, closeBracket + 1);
            if (closeBracket + 1 < addrPart.length()) {
                if (addrPart.charAt(closeBracket + 1) != ':') {
                    return null;
                }
                port = parseValidPort(addrPart.substring(closeBracket + 2));
                if (port == null) {
                    return null;
                }
            }
        } else {
            int firstColon = addrPart.indexOf(':');
            int lastColon = addrPart.lastIndexOf(':');
            if (firstColon == -1) {
                host = addrPart;
            } else if (firstColon == lastColon) {
                host = addrPart.substring(0, lastColon);
                if (host.isEmpty()) {
                    return null;
                }
                port = parseValidPort(addrPart.substring(lastColon + 1));
                if (port == null) {
                    return null;
                }
            } else {
                // Unbracketed IPv6 literal without port
                host = addrPart;
            }
        }

        if (host.isEmpty()) {
            return null;
        }

        LightningNodeUri.Builder builder = new LightningNodeUri.Builder()
                .setPubKey(pubKey)
                .setHost(host);
        if (port != null) {
            builder.setPort(port);
        }
        return builder.build();
    }

    private static Integer parseValidPort(String rawPort) {
        if (rawPort == null || rawPort.trim().isEmpty()) {
            return null;
        }
        try {
            int p = Integer.parseInt(rawPort.trim());
            if (p > 0 && p <= 65535) {
                return p;
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    private boolean finishWithNode(LightningNodeUri nodeUri) {
        if (BackendConfigsManager.getInstance().hasAnyBackendConfigs()) {
            Intent intent = new Intent();
            intent.putExtra(EXTRA_NODE_URI, nodeUri);
            setResult(RESULT_OK, intent);
            finish();
            return true;
        } else {
            showError(getResources().getString(R.string.demo_setupNodeFirst), 5000);
            return false;
        }
    }
}
