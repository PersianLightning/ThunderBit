package app.michaelwuensch.bitbanana.listViews.watchtowerSessions;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.content.res.AppCompatResources;
import androidx.appcompat.view.menu.MenuBuilder;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import app.michaelwuensch.bitbanana.R;
import app.michaelwuensch.bitbanana.backends.BackendManager;
import app.michaelwuensch.bitbanana.baseClasses.BaseAppCompatActivity;
import app.michaelwuensch.bitbanana.customView.BBButton;
import app.michaelwuensch.bitbanana.customView.BBInfoLineView;
import app.michaelwuensch.bitbanana.listViews.contacts.ScanContactActivity;
import app.michaelwuensch.bitbanana.listViews.watchtowerSessions.itemDetails.SessionDetailBSDFragment;
import app.michaelwuensch.bitbanana.listViews.watchtowerSessions.items.WatchtowerSessionListItem;
import app.michaelwuensch.bitbanana.models.Watchtower;
import app.michaelwuensch.bitbanana.models.WatchtowerSession;
import app.michaelwuensch.bitbanana.util.AliasManager;
import app.michaelwuensch.bitbanana.util.ApiUtil;
import app.michaelwuensch.bitbanana.util.BBLog;
import app.michaelwuensch.bitbanana.util.ClipBoardUtil;
import app.michaelwuensch.bitbanana.util.LightningNodeUriParser;
import app.michaelwuensch.bitbanana.util.RefConstants;
import app.michaelwuensch.bitbanana.util.UserGuardian;
import app.michaelwuensch.bitbanana.wallet.Wallet;
import io.reactivex.rxjava3.disposables.CompositeDisposable;

public class WatchtowerDetailsActivity extends BaseAppCompatActivity implements WatchtowerSessionSelectListener {

    static final String LOG_TAG = WatchtowerDetailsActivity.class.getSimpleName();
    public static final int RESPONSE_CODE_REMOVE_WATCHTOWER = 214;
    public static final String EXTRA_WATCHTOWER = "extraWatchtower";

    private RecyclerView mRecyclerView;
    private WatchtowerSessionItemAdapter mAdapter;
    private RecyclerView.LayoutManager mLayoutManager;
    private TextView mEmptyListText;

    private CompositeDisposable mCompositeDisposable;
    private Watchtower mWatchtower;

    private ImageView mIvState;
    private TextView mTvState;
    private TextView mTvPubkey;
    private ImageView mIvPubkeyCopyIcon;
    private TextView mTVAddress;
    private ImageView mIvAddressCopyIcon;
    private Menu mMenu;
    private List<WatchtowerSessionListItem> mSessionItems;
    private TextView mTvSessionsHeading;
    private View mSessionsContainer;
    private View mTeosDetailsContainer;
    private BBInfoLineView mTeosAvailableSlots;
    private BBInfoLineView mTeosSubscriptionStart;
    private BBInfoLineView mTeosSubscriptionExpiry;
    private BBInfoLineView mTeosAcceptedAppointments;
    private BBInfoLineView mTeosPendingAppointments;
    private BBInfoLineView mTeosInvalidAppointments;
    private TextView mTeosMisbehavingWarning;
    private BBButton mTeosPingButton;
    private BBButton mTeosRetryButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_watchtower_details);

        mIvState = findViewById(R.id.stateImage);
        mTvState = findViewById(R.id.stateText);
        mTvPubkey = findViewById(R.id.remotePubKeyText);
        mIvPubkeyCopyIcon = findViewById(R.id.remotePubKeyCopyIcon);
        mTVAddress = findViewById(R.id.remoteAddress);
        mIvAddressCopyIcon = findViewById(R.id.remoteAddressCopyIcon);
        mTvSessionsHeading = findViewById(R.id.sessionsHeading);
        mSessionsContainer = findViewById(R.id.sessionsContainer);
        mTeosDetailsContainer = findViewById(R.id.teosDetailsContainer);
        mTeosAvailableSlots = findViewById(R.id.teosAvailableSlots);
        mTeosSubscriptionStart = findViewById(R.id.teosSubscriptionStart);
        mTeosSubscriptionExpiry = findViewById(R.id.teosSubscriptionExpiry);
        mTeosAcceptedAppointments = findViewById(R.id.teosAcceptedAppointments);
        mTeosPendingAppointments = findViewById(R.id.teosPendingAppointments);
        mTeosInvalidAppointments = findViewById(R.id.teosInvalidAppointments);
        mTeosMisbehavingWarning = findViewById(R.id.teosMisbehavingWarning);
        mTeosPingButton = findViewById(R.id.teosPingButton);
        mTeosRetryButton = findViewById(R.id.teosRetryButton);

        mTeosPingButton.setOnClickListener(v -> pingTeosWatchtower());
        mTeosRetryButton.setOnClickListener(v -> retryTeosWatchtower());

        mCompositeDisposable = new CompositeDisposable();

        if (getIntent().getExtras() != null) {
            Bundle extras = getIntent().getExtras();
            mWatchtower = (Watchtower) extras.getSerializable(EXTRA_WATCHTOWER);
        }

        mRecyclerView = findViewById(R.id.sessionList);
        mEmptyListText = findViewById(R.id.listEmpty);

        mSessionItems = new ArrayList<>();

        // use a linear layout manager
        mLayoutManager = new LinearLayoutManager(WatchtowerDetailsActivity.this);
        mRecyclerView.setLayoutManager(mLayoutManager);

        // create and set adapter
        mAdapter = new WatchtowerSessionItemAdapter(this);
        mRecyclerView.setAdapter(mAdapter);


        if (mWatchtower != null) {
            bindWatchtower(mWatchtower);
            if (mWatchtower.isTeos() && mWatchtower.getAppointmentsCount() < 0) {
                reloadWatchtowerInfo();
            }
        }
    }

    private void bindWatchtower(Watchtower watchtower) {
        setTitle(AliasManager.getInstance().getAlias(watchtower.getPubKey()));

        updateMenuVisibilities();

        if (watchtower.isTeos()) {
            bindTeosStatus(watchtower);
        } else if (watchtower.getIsActive()) {
            mIvState.setImageDrawable(AppCompatResources.getDrawable(WatchtowerDetailsActivity.this, R.drawable.outline_visibility_24));
            mTvState.setText(R.string.active);
            mTvState.setTextColor(getResources().getColor(R.color.green));
        } else {
            mIvState.setImageDrawable(AppCompatResources.getDrawable(WatchtowerDetailsActivity.this, R.drawable.outline_visibility_off_24));
            mTvState.setText(R.string.inactive);
            mTvState.setTextColor(getResources().getColor(R.color.red));
        }

        ////// General section
        mTvPubkey.setText(watchtower.getPubKey());
        mIvPubkeyCopyIcon.setOnClickListener(view1 -> ClipBoardUtil.copyToClipboard(WatchtowerDetailsActivity.this, "WatchtowerPubKey", watchtower.getPubKey()));

        String address = getFirstAddress(watchtower);
        mTVAddress.setText(address);
        mIvAddressCopyIcon.setVisibility(address.isEmpty() ? View.GONE : View.VISIBLE);
        mIvAddressCopyIcon.setOnClickListener(view1 -> {
            if (!address.isEmpty()) {
                ClipBoardUtil.copyToClipboard(WatchtowerDetailsActivity.this, "WatchtowerAddress", address);
            }
        });

        if (watchtower.isTeos()) {
            mTvSessionsHeading.setVisibility(View.GONE);
            mSessionsContainer.setVisibility(View.GONE);
            mTeosDetailsContainer.setVisibility(View.VISIBLE);
            bindTeosDetails(watchtower);
        } else {
            mTvSessionsHeading.setVisibility(View.VISIBLE);
            mSessionsContainer.setVisibility(View.VISIBLE);
            mTeosDetailsContainer.setVisibility(View.GONE);
            updateSessionsDisplayList();
        }
    }

    private void bindTeosStatus(Watchtower watchtower) {
        String status = watchtower.getTeosStatus() != null ? watchtower.getTeosStatus() : "";
        switch (status) {
            case "reachable":
                mIvState.setImageDrawable(AppCompatResources.getDrawable(this, R.drawable.outline_visibility_24));
                mTvState.setText(R.string.teos_status_reachable);
                mTvState.setTextColor(getResources().getColor(R.color.green));
                break;
            case "temporary_unreachable":
                mIvState.setImageDrawable(AppCompatResources.getDrawable(this, R.drawable.outline_visibility_off_24));
                mTvState.setText(R.string.teos_status_temporary_unreachable);
                mTvState.setTextColor(getResources().getColor(R.color.banana_yellow));
                break;
            case "unreachable":
                mIvState.setImageDrawable(AppCompatResources.getDrawable(this, R.drawable.outline_visibility_off_24));
                mTvState.setText(R.string.teos_status_unreachable);
                mTvState.setTextColor(getResources().getColor(R.color.red));
                break;
            case "subscription_error":
                mIvState.setImageDrawable(AppCompatResources.getDrawable(this, R.drawable.outline_visibility_off_24));
                mTvState.setText(R.string.teos_status_subscription_error);
                mTvState.setTextColor(getResources().getColor(R.color.red));
                break;
            case "misbehaving":
                mIvState.setImageDrawable(AppCompatResources.getDrawable(this, R.drawable.outline_visibility_off_24));
                mTvState.setText(R.string.teos_status_misbehaving);
                mTvState.setTextColor(getResources().getColor(R.color.red));
                break;
            default:
                mIvState.setImageDrawable(AppCompatResources.getDrawable(this, R.drawable.outline_visibility_off_24));
                mTvState.setText(status.isEmpty() ? getString(R.string.inactive) : status);
                mTvState.setTextColor(getResources().getColor(R.color.red));
                break;
        }
    }

    private void bindTeosDetails(Watchtower watchtower) {
        mTeosAvailableSlots.setData(String.valueOf(watchtower.getAvailableSlots()));
        mTeosSubscriptionStart.setData(String.valueOf(watchtower.getSubscriptionStart()));

        long expiry = watchtower.getSubscriptionExpiry();
        String expiryText = String.valueOf(expiry);
        if (expiry > 0 && Wallet.getInstance().getCurrentNodeInfo() != null && Wallet.getInstance().getCurrentNodeInfo().getBlockHeight() > 0) {
            long remaining = expiry - Wallet.getInstance().getCurrentNodeInfo().getBlockHeight();
            if (remaining > 0) {
                expiryText = expiry + " (" + getString(R.string.teos_blocks_remaining, remaining) + ")";
            } else {
                expiryText = expiry + " (" + getString(R.string.teos_subscription_expired) + ")";
            }
        }
        mTeosSubscriptionExpiry.setData(expiryText);

        if (watchtower.getAppointmentsCount() >= 0) {
            mTeosAcceptedAppointments.setVisibility(View.VISIBLE);
            mTeosAcceptedAppointments.setData(String.valueOf(watchtower.getAppointmentsCount()));
        } else {
            mTeosAcceptedAppointments.setVisibility(View.GONE);
        }

        mTeosPendingAppointments.setData(String.valueOf(watchtower.getPendingAppointmentsCount()));
        mTeosInvalidAppointments.setData(String.valueOf(watchtower.getInvalidAppointmentsCount()));
        mTeosMisbehavingWarning.setVisibility(watchtower.hasMisbehavingProof() ? View.VISIBLE : View.GONE);
        mTeosRetryButton.setVisibility(watchtower.isTeosRetryable() ? View.VISIBLE : View.GONE);
    }

    private static String getFirstAddress(Watchtower watchtower) {
        if (watchtower != null && watchtower.getAddress() != null && !watchtower.getAddress().isEmpty() && watchtower.getAddress().get(0) != null) {
            return watchtower.getAddress().get(0);
        }
        return "";
    }

    private void updateSessionsDisplayList() {

        if (Wallet.getInstance().isConnectedToNode()) {

            BBLog.v(LOG_TAG, "Update Sessions list.");

            mSessionItems.clear();
            for (WatchtowerSession session : mWatchtower.getSessions()) {
                WatchtowerSessionListItem currItem = new WatchtowerSessionListItem(session);
                mSessionItems.add(currItem);
            }

            String sessionsHeading = getString(R.string.watchtower_sessions) + " (" + mSessionItems.size() + ")";
            mTvSessionsHeading.setText(sessionsHeading);

            // Show "No sessions" if the list is empty
            if (mWatchtower.getSessions().isEmpty()) {
                mEmptyListText.setVisibility(View.VISIBLE);
            } else {
                mEmptyListText.setVisibility(View.GONE);
            }

            // Update the list view
            mAdapter.replaceAll(mSessionItems);
        }
    }

    @SuppressLint("RestrictedApi")
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.watchtower_details_menu, menu);

        if (menu instanceof MenuBuilder) {
            MenuBuilder m = (MenuBuilder) menu;

            //noinspection RestrictedApi
            m.setOptionalIconsVisible(true);
        }

        mMenu = menu;
        updateMenuVisibilities();

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle action bar item clicks here.
        int id = item.getItemId();

        switch (id) {
            case R.id.action_deactivate:
                deactivateWatchtower();
                break;
            case R.id.action_reactivate:
                reactivateWatchtower();
                break;
            case R.id.action_remove:
                removeWatchtower();
                break;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mCompositeDisposable.dispose();
    }

    private void deactivateWatchtower() {
        mCompositeDisposable.add(BackendManager.api().deactivateWatchtower(mWatchtower.getPubKey())
                .timeout(ApiUtil.getBackendTimeout(), TimeUnit.SECONDS)
                .subscribe(response -> {
                    BBLog.d(LOG_TAG, "Successfully deactivated watchtower. New state: " + response);
                    reloadWatchtowerInfo();
                }, throwable -> {
                    BBLog.e(LOG_TAG, "Error deactivating watchtower: " + throwable.getMessage());
                    showError(throwable.getMessage(), RefConstants.ERROR_DURATION_MEDIUM);
                }));
    }

    private void reactivateWatchtower() {
        mCompositeDisposable.add(BackendManager.api().addWatchtower(mWatchtower.getPubKey(), getFirstAddress(mWatchtower))
                .timeout(ApiUtil.getBackendTimeout(), TimeUnit.SECONDS)
                .subscribe(() -> {
                    BBLog.d(LOG_TAG, "Successfully added watchtower.");
                    reloadWatchtowerInfo();
                }, throwable -> {
                    BBLog.e(LOG_TAG, "Error reactivating watchtower: " + throwable.getMessage());
                    showError(throwable.getMessage(), RefConstants.ERROR_DURATION_MEDIUM);
                }));
    }

    private void pingTeosWatchtower() {
        mTeosPingButton.setEnabled(false);
        mCompositeDisposable.add(BackendManager.api().pingWatchtower(mWatchtower.getPubKey())
                .timeout(ApiUtil.getBackendTimeout(), TimeUnit.SECONDS)
                .subscribe(response -> {
                    mTeosPingButton.setEnabled(true);
                    String msg = (response != null && !response.trim().isEmpty())
                            ? response
                            : getString(R.string.teos_status_reachable);
                    Toast.makeText(WatchtowerDetailsActivity.this, msg, Toast.LENGTH_LONG).show();
                    reloadWatchtowerInfo();
                }, throwable -> {
                    mTeosPingButton.setEnabled(true);
                    BBLog.e(LOG_TAG, "Error pinging watchtower: " + throwable.getMessage());
                    showError(throwable.getMessage(), RefConstants.ERROR_DURATION_MEDIUM);
                    reloadWatchtowerInfo();
                }));
    }

    private void retryTeosWatchtower() {
        mTeosRetryButton.setEnabled(false);
        mCompositeDisposable.add(BackendManager.api().retryWatchtower(mWatchtower.getPubKey())
                .timeout(ApiUtil.getBackendTimeout(), TimeUnit.SECONDS)
                .subscribe(response -> {
                    mTeosRetryButton.setEnabled(true);
                    String msg = (response != null && !response.trim().isEmpty())
                            ? response
                            : getString(R.string.teos_retry_pending);
                    Toast.makeText(WatchtowerDetailsActivity.this, msg, Toast.LENGTH_LONG).show();
                    reloadWatchtowerInfo();
                }, throwable -> {
                    mTeosRetryButton.setEnabled(true);
                    BBLog.e(LOG_TAG, "Error retrying watchtower: " + throwable.getMessage());
                    showError(throwable.getMessage(), RefConstants.ERROR_DURATION_MEDIUM);
                    reloadWatchtowerInfo();
                }));
    }

    private void removeWatchtower() {
        if (mWatchtower.isTeos()) {
            new AlertDialog.Builder(WatchtowerDetailsActivity.this)
                    .setTitle(R.string.teos_abandon_tower)
                    .setMessage(R.string.teos_abandon_tower_confirm)
                    .setCancelable(true)
                    .setPositiveButton(R.string.teos_abandon_tower, (dialog, whichButton) -> removeWatchtowerPart2())
                    .setNegativeButton(R.string.cancel, (dialog, whichButton) -> {
                    })
                    .show();
            return;
        }
        if (mWatchtower.hasNonExhaustedSessions())
            new UserGuardian(WatchtowerDetailsActivity.this, new UserGuardian.OnGuardianConfirmedListener() {
                @Override
                public void onConfirmed() {
                    removeWatchtowerPart2();
                }

                @Override
                public void onCancelled() {

                }
            }).dumbRemoveWatchtower();
        else
            removeWatchtowerPart2();
    }

    private void removeWatchtowerPart2() {
        mCompositeDisposable.add(BackendManager.api().removeWatchtower(mWatchtower.getPubKey())
                .timeout(ApiUtil.getBackendTimeout(), TimeUnit.SECONDS)
                .subscribe(() -> {
                    BBLog.d(LOG_TAG, "Successfully removed watchtower.");
                    Intent intentRemoveWatchtower = new Intent();
                    String address = getFirstAddress(mWatchtower);
                    intentRemoveWatchtower.putExtra(ScanContactActivity.EXTRA_NODE_URI, LightningNodeUriParser.parseNodeUri(mWatchtower.getPubKey() + "@" + address));
                    setResult(RESPONSE_CODE_REMOVE_WATCHTOWER, intentRemoveWatchtower);
                    finish();
                }, throwable -> {
                    BBLog.e(LOG_TAG, "Error removing watchtower: " + throwable.getMessage());
                    showError(throwable.getMessage(), RefConstants.ERROR_DURATION_MEDIUM);
                }));
    }

    private void reloadWatchtowerInfo() {
        mCompositeDisposable.add(BackendManager.api().getWatchtower(mWatchtower.getPubKey())
                .timeout(ApiUtil.getBackendTimeout(), TimeUnit.SECONDS)
                .subscribe(response -> {
                    BBLog.d(LOG_TAG, "Successfully fetched watchtower info.");
                    mWatchtower = response;
                    bindWatchtower(mWatchtower);
                }, throwable -> {
                    BBLog.e(LOG_TAG, "Error fetching watchtower info: " + throwable.getMessage());
                    showError(throwable.getMessage(), RefConstants.ERROR_DURATION_MEDIUM);
                }));
    }

    private void updateMenuVisibilities() {
        if (mMenu != null && mWatchtower != null) {
            if (mWatchtower.isTeos()) {
                mMenu.findItem(R.id.action_deactivate).setVisible(false);
                mMenu.findItem(R.id.action_reactivate).setVisible(false);
                mMenu.findItem(R.id.action_remove).setTitle(R.string.teos_abandon_tower);
            } else {
                mMenu.findItem(R.id.action_deactivate).setVisible(mWatchtower.getIsActive());
                mMenu.findItem(R.id.action_reactivate).setVisible(!mWatchtower.getIsActive());
                mMenu.findItem(R.id.action_remove).setTitle(R.string.remove);
            }
        }
    }

    @Override
    public void onWatchtowerSessionSelect(Serializable session) {
        Bundle bundle = new Bundle();
        SessionDetailBSDFragment sessionDetailBSDFragment = new SessionDetailBSDFragment();
        bundle.putSerializable(SessionDetailBSDFragment.ARGS_SESSION, session);
        sessionDetailBSDFragment.setArguments(bundle);
        sessionDetailBSDFragment.show(getSupportFragmentManager(), SessionDetailBSDFragment.TAG);
    }
}
