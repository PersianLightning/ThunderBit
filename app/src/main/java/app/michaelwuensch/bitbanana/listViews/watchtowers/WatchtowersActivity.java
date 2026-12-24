package app.michaelwuensch.bitbanana.listViews.watchtowers;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import app.michaelwuensch.bitbanana.OwnWatchtowerActivity;
import app.michaelwuensch.bitbanana.R;
import app.michaelwuensch.bitbanana.backendConfigs.BackendConfig;
import app.michaelwuensch.bitbanana.backendConfigs.BackendConfigsManager;
import app.michaelwuensch.bitbanana.backends.BackendManager;
import app.michaelwuensch.bitbanana.backends.coreLightning.connection.CoreLightningRestClient;
import app.michaelwuensch.bitbanana.baseClasses.BaseAppCompatActivity;
import app.michaelwuensch.bitbanana.customView.BBButton;
import app.michaelwuensch.bitbanana.listViews.backendConfigs.ManageBackendConfigsActivity;
import app.michaelwuensch.bitbanana.listViews.watchtowerSessions.WatchtowerDetailsActivity;
import app.michaelwuensch.bitbanana.listViews.watchtowers.items.WatchtowerListItem;
import app.michaelwuensch.bitbanana.models.LightningNodeUri;
import app.michaelwuensch.bitbanana.models.Watchtower;
import app.michaelwuensch.bitbanana.setup.ManualSetup;
import app.michaelwuensch.bitbanana.util.AliasManager;
import app.michaelwuensch.bitbanana.util.ApiUtil;
import app.michaelwuensch.bitbanana.util.BBLog;
import app.michaelwuensch.bitbanana.util.FeatureManager;
import app.michaelwuensch.bitbanana.util.HelpDialogUtil;
import app.michaelwuensch.bitbanana.util.RefConstants;
import app.michaelwuensch.bitbanana.wallet.Wallet;
import app.michaelwuensch.bitbanana.wallet.Wallet_NodesAndPeers;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;

public class WatchtowersActivity extends BaseAppCompatActivity implements WatchtowerSelectListener, SwipeRefreshLayout.OnRefreshListener {

    private static final String LOG_TAG = WatchtowersActivity.class.getSimpleName();
    private static int REQUEST_CODE_ADD_WATCHTOWER = 111;
    private static int REQUEST_CODE_WATCHTOWER_ACTION = 112;

    private RecyclerView mRecyclerView;
    private WatchtowerItemAdapter mAdapter;
    private RecyclerView.LayoutManager mLayoutManager;
    private SwipeRefreshLayout mSwipeRefreshLayout;

    private List<WatchtowerListItem> mWatchtowerItems;
    private TextView mEmptyListText;
    private TextView mClientNotActiveText;
    private View mClnRestSetupLayout;
    private BBButton mClnRestConfigureButton;
    private View mOwnWatchtowerLayout;
    private BBButton mOwnWatchtowerButton;
    private LightningNodeUri mOwnWatchtowerUri;
    private CompositeDisposable mCompositeDisposable;
    private Disposable mListWatchtowersDisposable;
    private boolean mIsLoadingWatchtowers = false;
    private boolean mSkipNextResumeRefresh = false;
    private boolean mHasShownClnRestDialog = false;
    private FloatingActionButton mFab;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_watchtowers);
        mCompositeDisposable = new CompositeDisposable();

        // Own watchtower (LND only; CLN does not expose an own watchtower server)
        mOwnWatchtowerLayout = findViewById(R.id.ownWatchtowerLayout);
        mOwnWatchtowerButton = findViewById(R.id.ownWatchtowerButton);
        if (BackendManager.getCurrentBackendType() != BackendConfig.BackendType.CORE_LIGHTNING_GRPC) {
            mCompositeDisposable.add(BackendManager.api().getOwnWatchtowerInfo().subscribe(response -> {
                        mOwnWatchtowerLayout.setVisibility(View.VISIBLE);
                        mOwnWatchtowerUri = response;
                    }
                    , throwable -> {
                        BBLog.w(LOG_TAG, "Fetching own watchtower info failed." + throwable.getMessage());
                    }));
        }
        mOwnWatchtowerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(WatchtowersActivity.this, OwnWatchtowerActivity.class);
                intent.putExtra("lightningNodeUri", mOwnWatchtowerUri);
                startActivity(intent);
            }
        });

        // SwipeRefreshLayout
        mSwipeRefreshLayout = findViewById(R.id.swiperefresh);
        mSwipeRefreshLayout.setOnRefreshListener(this);
        mSwipeRefreshLayout.setProgressBackgroundColorSchemeColor(getResources().getColor(R.color.sea_blue_gradient));
        mSwipeRefreshLayout.setColorSchemeColors(getResources().getColor(R.color.white));

        mRecyclerView = findViewById(R.id.watchtowerList);
        mEmptyListText = findViewById(R.id.listEmpty);
        mEmptyListText.setVisibility(View.GONE);
        mClientNotActiveText = findViewById(R.id.wtClientNotActive);
        mClnRestSetupLayout = findViewById(R.id.clnRestSetupLayout);
        mClnRestConfigureButton = findViewById(R.id.clnRestConfigureButton);
        mClnRestConfigureButton.setOnClickListener(v -> openClnConnectionSettings());

        mWatchtowerItems = new ArrayList<>();

        // use a linear layout manager
        mLayoutManager = new LinearLayoutManager(WatchtowersActivity.this);
        mRecyclerView.setLayoutManager(mLayoutManager);

        // create and set adapter
        mAdapter = new WatchtowerItemAdapter(this);
        mRecyclerView.setAdapter(mAdapter);

        mFab = findViewById(R.id.fab);
        mFab.setVisibility(View.GONE);
        mFab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (BackendManager.hasBackendConfigs()) {
                    // Add a new peer
                    Intent intent = new Intent(WatchtowersActivity.this, ScanWatchtowerActivity.class);
                    startActivityForResult(intent, REQUEST_CODE_ADD_WATCHTOWER);
                } else {
                    Toast.makeText(WatchtowersActivity.this, R.string.demo_setupNodeFirst, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (mSkipNextResumeRefresh) {
            mSkipNextResumeRefresh = false;
            return;
        }

        // Update the list
        updateWatchtowersDisplayList(false);
    }

    private void updateWatchtowersDisplayList(boolean forceRefresh) {

        if (BackendConfigsManager.getInstance().hasAnyBackendConfigs()) {
            if (Wallet.getInstance().isConnectedToNode()) {
                BackendConfig currentConfig = BackendManager.getCurrentBackendConfig();
                if (BackendManager.getCurrentBackendType() == BackendConfig.BackendType.CORE_LIGHTNING_GRPC
                        && (currentConfig == null || !currentConfig.hasClnRestConfig())) {
                    showClnRestNotConfiguredState();
                    return;
                }

                mHasShownClnRestDialog = false;

                if (!forceRefresh && mIsLoadingWatchtowers) {
                    BBLog.d(LOG_TAG, "Skipping duplicate listWatchtowers request while one is already in flight.");
                    return;
                }

                if (mListWatchtowersDisposable != null && !mListWatchtowersDisposable.isDisposed()) {
                    mListWatchtowersDisposable.dispose();
                }

                BBLog.v(LOG_TAG, "Update Watchtower list.");
                mIsLoadingWatchtowers = true;
                mEmptyListText.setVisibility(View.GONE);
                mClientNotActiveText.setVisibility(View.GONE);
                mClnRestSetupLayout.setVisibility(View.GONE);
                mSwipeRefreshLayout.post(() -> {
                    if (mIsLoadingWatchtowers) {
                        mSwipeRefreshLayout.setRefreshing(true);
                    }
                });

                mListWatchtowersDisposable = BackendManager.api().listWatchtowers()
                        .timeout(ApiUtil.getBackendTimeout(), TimeUnit.SECONDS)
                        .observeOn(AndroidSchedulers.mainThread())
                        .doFinally(() -> {
                            mIsLoadingWatchtowers = false;
                            mSwipeRefreshLayout.setRefreshing(false);
                        })
                        .subscribe(response -> {
                                    BBLog.d(LOG_TAG, "List watchtowers successful.");
                                    mFab.setVisibility(View.VISIBLE);
                                    mClientNotActiveText.setVisibility(View.GONE);
                                    mClnRestSetupLayout.setVisibility(View.GONE);
                                    mWatchtowerItems.clear();
                                    ArrayList<String> watchtowersToFetchInfo = new ArrayList<>();
                                    for (Watchtower watchtower : response) {
                                        WatchtowerListItem currItem = new WatchtowerListItem(watchtower);
                                        mWatchtowerItems.add(currItem);
                                        if (!watchtower.isTeos() && !AliasManager.getInstance().hasUpToDateAliasInfo(watchtower.getPubKey()))
                                            watchtowersToFetchInfo.add(watchtower.getPubKey());
                                    }
                                    // Show "No watchtowers" only after a successful empty response
                                    if (mWatchtowerItems.size() == 0) {
                                        mEmptyListText.setVisibility(View.VISIBLE);
                                    } else {
                                        mEmptyListText.setVisibility(View.GONE);
                                    }

                                    // Set number in activity title
                                    if (mWatchtowerItems.size() > 0) {
                                        String title = getResources().getString(R.string.activity_watchtowers) + " (" + mWatchtowerItems.size() + ")";
                                        setTitle(title);
                                    } else {
                                        setTitle(getResources().getString(R.string.activity_watchtowers));
                                    }

                                    // Update the list view
                                    mAdapter.replaceAll(mWatchtowerItems);


                                    // Fetch aliases for non-TEOS watchtowers if necessary
                                    if (watchtowersToFetchInfo.size() > 0) {
                                        BBLog.d(LOG_TAG, "Fetching node info for " + watchtowersToFetchInfo.size() + " nodes.");

                                        mCompositeDisposable.add(Observable.range(0, watchtowersToFetchInfo.size())
                                                .concatMap(i -> Observable.just(i).delay(100, TimeUnit.MILLISECONDS))
                                                .doOnNext(integer -> Wallet_NodesAndPeers.getInstance().fetchNodeInfo(watchtowersToFetchInfo.get(integer), integer == watchtowersToFetchInfo.size() - 1, true, new Wallet_NodesAndPeers.NodeInfoFetchedListener() {
                                                    @Override
                                                    public void onNodeInfoFetched(String pubkey) {
                                                        if (pubkey.equals(watchtowersToFetchInfo.get(watchtowersToFetchInfo.size() - 1)))
                                                            updateWatchtowersDisplayList(false);
                                                    }
                                                }))
                                                .subscribe());
                                    }
                                }
                                , throwable -> {
                                    BBLog.w(LOG_TAG, "Fetching watchtower list failed." + throwable.getMessage());
                                    mFab.setVisibility(View.GONE);
                                    if (isClnRestNotConfigured(throwable)) {
                                        showClnRestNotConfiguredState();
                                        return;
                                    } else if (BackendManager.getCurrentBackendType() == BackendConfig.BackendType.CORE_LIGHTNING_GRPC) {
                                        String errMsg = throwable.getMessage();
                                        if (errMsg != null && !errMsg.trim().isEmpty()) {
                                            mClientNotActiveText.setText(getString(R.string.cln_watchtower_error, errMsg));
                                        } else {
                                            mClientNotActiveText.setText(R.string.cln_watchtower_unavailable);
                                        }
                                    } else {
                                        mClientNotActiveText.setText(R.string.lnd_watchtower_client_inactive);
                                    }
                                    mClnRestSetupLayout.setVisibility(View.GONE);
                                    mClientNotActiveText.setVisibility(View.VISIBLE);
                                    mEmptyListText.setVisibility(View.GONE);
                                });
                mCompositeDisposable.add(mListWatchtowersDisposable);
            }
        }
    }

    private void showClnRestNotConfiguredState() {
        mIsLoadingWatchtowers = false;
        mSwipeRefreshLayout.setRefreshing(false);
        mFab.setVisibility(View.GONE);
        mEmptyListText.setVisibility(View.GONE);
        mClientNotActiveText.setVisibility(View.GONE);
        mWatchtowerItems.clear();
        mAdapter.replaceAll(mWatchtowerItems);
        setTitle(getResources().getString(R.string.activity_watchtowers));
        mClnRestSetupLayout.setVisibility(View.VISIBLE);

        if (!mHasShownClnRestDialog && !isFinishing()) {
            mHasShownClnRestDialog = true;
            View titleView = LayoutInflater.from(this).inflate(R.layout.help_dialog_title, null);
            new AlertDialog.Builder(this)
                    .setCustomTitle(titleView)
                    .setMessage(R.string.cln_watchtower_rest_not_configured)
                    .setCancelable(true)
                    .setPositiveButton(R.string.cln_watchtower_configure, (dialog, which) -> openClnConnectionSettings())
                    .setNegativeButton(R.string.ok, (dialog, which) -> {
                    })
                    .show();
        }
    }

    private void openClnConnectionSettings() {
        BackendConfig currentConfig = BackendManager.getCurrentBackendConfig();
        if (currentConfig != null && currentConfig.getId() != null) {
            Intent intent = new Intent(WatchtowersActivity.this, ManualSetup.class);
            intent.putExtra(ManageBackendConfigsActivity.NODE_ID, currentConfig.getId());
            startActivity(intent);
        }
    }

    @Override
    public void onWatchtowerSelect(Serializable watchtower) {
        if (watchtower != null) {
            Intent intentWatchtowerDetails = new Intent(this, WatchtowerDetailsActivity.class);
            intentWatchtowerDetails.putExtra(WatchtowerDetailsActivity.EXTRA_WATCHTOWER, watchtower);
            startActivityForResult(intentWatchtowerDetails, REQUEST_CODE_WATCHTOWER_ACTION);
        }
    }

    @Override
    protected void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.search_menu, menu);
        MenuItem menuItem = menu.findItem(R.id.searchButton);
        SearchView searchView = (SearchView) menuItem.getActionView();
        searchView.setQueryHint(getResources().getString(R.string.search));

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                final List<WatchtowerListItem> filteredWatchtowerList = filter(mWatchtowerItems, newText);
                mAdapter.replaceAll(filteredWatchtowerList);
                mRecyclerView.scrollToPosition(0);
                return true;
            }
        });
        if (FeatureManager.isHelpButtonsEnabled())
            getMenuInflater().inflate(R.menu.help_menu, menu);
        return true;
    }

    private static List<WatchtowerListItem> filter(List<WatchtowerListItem> watchtowers, String query) {
        final String lowerCaseQuery = query.toLowerCase();

        final List<WatchtowerListItem> filteredWatchtowerList = new ArrayList<>();
        for (WatchtowerListItem watchtower : watchtowers) {
            final String text = watchtower.getAlias().toLowerCase();
            if (text.contains(lowerCaseQuery)) {
                filteredWatchtowerList.add(watchtower);
            }
        }
        return filteredWatchtowerList;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle action bar item clicks here.
        int id = item.getItemId();

        if (id == R.id.helpButton) {
            if (BackendManager.getCurrentBackendType() == BackendConfig.BackendType.CORE_LIGHTNING_GRPC) {
                HelpDialogUtil.showDialog(WatchtowersActivity.this, getString(R.string.settings_featureWatchtowers_summary) + "\n\n" + getString(R.string.help_dialog_watchtowers_cln_teos));
            } else {
                HelpDialogUtil.showDialog(WatchtowersActivity.this, getString(R.string.settings_featureWatchtowers_summary) + "\n\n" + getString(R.string.help_dialog_watchtowers));
            }
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onRefresh() {
        if (BackendConfigsManager.getInstance().hasAnyBackendConfigs() && Wallet.getInstance().isConnectedToNode()) {
            updateWatchtowersDisplayList(true);
        } else {
            mSwipeRefreshLayout.setRefreshing(false);
        }
    }

    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_CODE_ADD_WATCHTOWER && resultCode == RESULT_OK) {
            if (data != null) {
                LightningNodeUri nodeUri = (LightningNodeUri) data.getSerializableExtra(ScanWatchtowerActivity.EXTRA_NODE_URI);
                if (nodeUri != null) {
                    mSkipNextResumeRefresh = true;
                    String address = nodeUri.hasPort() ? nodeUri.getHost() + ":" + nodeUri.getPort() : nodeUri.getHost();
                    mSwipeRefreshLayout.setRefreshing(true);
                    mCompositeDisposable.add(BackendManager.api().addWatchtower(nodeUri.getPubKey(), address)
                            .timeout(ApiUtil.getBackendTimeout(), TimeUnit.SECONDS)
                            .observeOn(AndroidSchedulers.mainThread())
                            .subscribe(() -> {
                                BBLog.d(LOG_TAG, "Successfully added watchtower.");
                                updateWatchtowersDisplayList(true);
                            }, throwable -> {
                                mSwipeRefreshLayout.setRefreshing(false);
                                BBLog.e(LOG_TAG, "Error adding watchtower: " + throwable.getMessage());
                                String errMsg = throwable.getMessage() != null && !throwable.getMessage().trim().isEmpty()
                                        ? throwable.getMessage()
                                        : getString(R.string.cln_watchtower_add_failed);
                                showError(errMsg, RefConstants.ERROR_DURATION_MEDIUM);
                            }));
                }
            }
        }

        if (requestCode == REQUEST_CODE_WATCHTOWER_ACTION) {
            if (resultCode == WatchtowerDetailsActivity.RESPONSE_CODE_REMOVE_WATCHTOWER) {
                mSkipNextResumeRefresh = true;
                new Handler().postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        updateWatchtowersDisplayList(true);
                    }
                }, 500);
            }
        }
    }

    private static boolean isClnRestNotConfigured(Throwable throwable) {
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 10) {
            if (current instanceof CoreLightningRestClient.ClnRestNotConfiguredException) {
                return true;
            }
            current = current.getCause();
            depth++;
        }
        return false;
    }
}
