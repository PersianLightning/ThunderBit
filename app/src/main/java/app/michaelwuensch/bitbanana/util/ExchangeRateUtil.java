package app.michaelwuensch.bitbanana.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.jetbrains.annotations.NotNull;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import app.michaelwuensch.bitbanana.R;
import app.michaelwuensch.bitbanana.baseClasses.App;
import app.michaelwuensch.bitbanana.connection.HttpClient;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Request;
import okhttp3.Response;


public class ExchangeRateUtil {

    private static final String LOG_TAG = ExchangeRateUtil.class.getSimpleName();

    private static final String MEMPOOL_GUIDE = "Mempool.guide";
    private static final String MEMPOOL_GUIDE_HOST = "https://mempool.guide";
    private static final String RATE = "rate";
    private static final String TIMESTAMP = "timestamp";

    private final Set<ExchangeRateUtil.ExchangeRateListener> mExchangeRateListeners = new HashSet<>();

    private static ExchangeRateUtil mInstance;


    private ExchangeRateUtil() {
    }

    public static ExchangeRateUtil getInstance() {
        if (mInstance == null) {
            mInstance = new ExchangeRateUtil();
        }

        return mInstance;
    }

    public void getExchangeRates(boolean force) {

        if (force || MonetaryUtil.getInstance().displaysAtLeastOneFiatCurrency() ||
                !PrefsUtil.getPrefs().contains(PrefsUtil.AVAILABLE_FIAT_CURRENCIES)) {

            String provider = PrefsUtil.getExchangeRateProvider();

            switch (provider) {
                case "Custom":
                    sendMempoolRequest(PrefsUtil.getCustomExchangeRateProviderHost());
                    break;
                case MEMPOOL_GUIDE:
                default:
                    sendMempoolRequest(MEMPOOL_GUIDE_HOST);
                    break;
            }

            BBLog.d(LOG_TAG, "Exchange rate request initiated");
        }
    }

    /**
     * Creates and sends a request that fetches fiat exchange rate data from a mempool instance.
     * When executed this request saves the result in shared preferences and
     * updates the currentCurrency of the MonetaryUtil Singleton.
     */
    private void sendMempoolRequest(String host) {
        if (host == null || host.isEmpty()) {
            BBLog.w(LOG_TAG, "Custom exchange rate provider host is empty.");
            return;
        }

        if (host.endsWith("/"))
            host = host.substring(0, host.length() - 1);

        if (!(host.startsWith("https://") || host.startsWith("http://")))
            if (host.toLowerCase().contains(".onion"))
                host = "http://" + host;
            else
                host = "https://" + host;

        Request rateRequest = new Request.Builder()
                .url(host + "/api/v1/prices")
                .build();

        HttpClient.getInstance().getClient().newCall(rateRequest).enqueue(new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                BBLog.w(LOG_TAG, "Fetching exchange rates from mempool instance failed");
                BBLog.w(LOG_TAG, e.getMessage());
                if (e.getMessage() != null)
                    if (e.getMessage().startsWith("Unable to resolve host") && e.getMessage().contains(".onion"))
                        new Handler(Looper.getMainLooper()).post(new Runnable() {
                            @Override
                            public void run() {
                                Context context = App.getAppContext();
                                if (context != null) {
                                    Toast.makeText(context, R.string.error_exchange_rate_requires_tor_toast, Toast.LENGTH_LONG).show();
                                }
                            }
                        });
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                BBLog.d(LOG_TAG, "Received exchange rates from mempool instance");
                String responseData = response.body().string();
                JSONObject responseJson = null;
                try {
                    responseJson = new JSONObject(responseData);
                } catch (JSONException e) {
                    BBLog.w(LOG_TAG, "mempool response could not be parsed as json");
                    BBLog.printStackTrace(e);
                    if (responseData.toLowerCase().contains("cloudflare") && responseData.toLowerCase().contains("captcha-bypass")) {
                        broadcastExchangeRateUpdateFailed(ExchangeRateListener.ERROR_CLOUDFLARE_BLOCKED_TOR, RefConstants.ERROR_DURATION_VERY_LONG);
                    }
                }
                if (responseJson != null) {
                    JSONObject responseRates = parseMempoolResponse(responseJson);
                    applyExchangeRatesAndSaveInPreferences(responseRates);
                }
            }
        });
    }


    /**
     * This function parses a mempool exchange rate response.
     * All the response parser functions return a similar formatted JSON Object
     * {"USD":{"rate":0.1231, "timestamp":...},"EUR":{...}}
     *
     * @param response a JSON response that comes from a mempool instance
     * @return
     */
    public JSONObject parseMempoolResponse(JSONObject response) {

        JSONObject formattedRates = new JSONObject();
        TreeMap<String, JSONObject> sortedRates = new TreeMap<>(); // TreeMap to sort the keys

        // loop through all returned currencies
        Iterator<String> iter = response.keys();
        while (iter.hasNext()) {
            String fiatCode = iter.next();
            if (fiatCode.equals("time"))
                continue;
            try {
                JSONObject currentCurrency = new JSONObject();
                currentCurrency.put(RATE, response.getDouble(fiatCode) * BBCurrency.RATE_BTC);
                currentCurrency.put(TIMESTAMP, System.currentTimeMillis() / 1000);
                sortedRates.put(fiatCode, currentCurrency);
            } catch (JSONException e) {
                BBLog.e(LOG_TAG, "Unable to read exchange rate from mempool response.");
            }
        }

        // Convert the sorted TreeMap back to JSONObject if necessary
        for (Map.Entry<String, JSONObject> entry : sortedRates.entrySet()) {
            try {
                formattedRates.put(entry.getKey(), entry.getValue());
            } catch (JSONException ignored) {

            }
        }

        return formattedRates;
    }

    private void applyExchangeRatesAndSaveInPreferences(JSONObject exchangeRates) {

        final SharedPreferences.Editor editor = PrefsUtil.editPrefs();
        editor.remove(PrefsUtil.AVAILABLE_FIAT_CURRENCIES);
        editor.commit();

        JSONArray availableCurrenciesArray = new JSONArray();


        // loop through all returned currencies and save them in the preferences.
        Iterator<String> iter = exchangeRates.keys();
        while (iter.hasNext()) {
            String rateCode = iter.next();
            try {
                JSONObject tempRate = exchangeRates.getJSONObject(rateCode);
                availableCurrenciesArray.put(rateCode);
                editor.putString("fiat_" + rateCode, tempRate.toString());

                // Update fiat currencies of the Monetary util
                MonetaryUtil.getInstance().updateCurrencyByCurrencyCode(rateCode);
            } catch (JSONException e) {
                BBLog.printStackTrace(e);
            }
        }

        // JSON Object that will hold all available currencies to later populate selection list in the settings.
        JSONObject availableCurrencies = new JSONObject();

        try {
            // Save the codes of all found currencies in a JSON object, which will then be stored on shared preferences
            availableCurrencies.put("currencies", availableCurrenciesArray);
            editor.putString(PrefsUtil.AVAILABLE_FIAT_CURRENCIES, availableCurrencies.toString());
        } catch (JSONException e) {
            BBLog.printStackTrace(e);
        }

        editor.commit();
        setDefaultCurrency();
        broadcastExchangeRateUpdate();
    }

    private void setDefaultCurrency() {
        // If this was the first time executed since installation, automatically set the
        // currency to correct currency according to the systems locale. Only do this,
        // if this currency is included in the fetched data.
        // The user might also have changed the provider and his currency is no longer available. Also switch to default in this case.
        if (!PrefsUtil.getPrefs().getBoolean(PrefsUtil.IS_DEFAULT_CURRENCY_SET, false) || !isCurrencyAvailable(PrefsUtil.getSecondCurrencyCode())) {
            String currencyCode = SystemUtil.getSystemCurrencyCode();
            if (currencyCode != null) {
                if (!PrefsUtil.getPrefs().getString("fiat_" + currencyCode, "").isEmpty()) {
                    final SharedPreferences.Editor editor = PrefsUtil.editPrefs();
                    editor.putBoolean(PrefsUtil.IS_DEFAULT_CURRENCY_SET, true);
                    editor.putString(PrefsUtil.SECOND_CURRENCY, currencyCode);
                    editor.commit();
                    MonetaryUtil.getInstance().reloadAllCurrencies();
                }
            }
        }

        // Handle currencies that are set in settings but are no longer available by the current exchange rate provider
        if (!isCurrencyAvailable(PrefsUtil.getThirdCurrencyCode())
                || !isCurrencyAvailable(PrefsUtil.getForthCurrencyCode())
                || !isCurrencyAvailable(PrefsUtil.getFifthCurrencyCode())) {
            final SharedPreferences.Editor editor = PrefsUtil.editPrefs();
            if (!isCurrencyAvailable(PrefsUtil.getThirdCurrencyCode()))
                editor.putString(PrefsUtil.THIRD_CURRENCY, "none");
            if (!isCurrencyAvailable(PrefsUtil.getForthCurrencyCode()))
                editor.putString(PrefsUtil.FORTH_CURRENCY, "none");
            if (!isCurrencyAvailable(PrefsUtil.getFifthCurrencyCode()))
                editor.putString(PrefsUtil.FIFTH_CURRENCY, "none");
            editor.commit();
            MonetaryUtil.getInstance().reloadAllCurrencies();
        }
    }

    private boolean isCurrencyAvailable(String currency) {
        if (BBCurrency.isBitcoinCurrencyCode(currency))
            return true;
        try {
            JSONObject jsonAvailableCurrencies = new JSONObject(PrefsUtil.getPrefs().getString(PrefsUtil.AVAILABLE_FIAT_CURRENCIES, PrefsUtil.DEFAULT_FIAT_CURRENCIES));
            JSONArray currencies = jsonAvailableCurrencies.getJSONArray("currencies");

            for (int i = 0, count = currencies.length(); i < count; i++) {
                if (currencies.getString(i).equals(currency)) {
                    return true;
                }
            }
        } catch (JSONException e) {
            BBLog.e(LOG_TAG, "Error reading JSON from Preferences: " + e.getMessage());
        }
        return false;
    }

    // Event handling to notify all registered listeners to an exchange rate change.

    private void broadcastExchangeRateUpdate() {
        for (ExchangeRateUtil.ExchangeRateListener listener : mExchangeRateListeners) {
            listener.onExchangeRatesUpdated();
        }
    }

    private void broadcastExchangeRateUpdateFailed(int error, int duration) {
        for (ExchangeRateUtil.ExchangeRateListener listener : mExchangeRateListeners) {
            listener.onExchangeRateUpdateFailed(error, duration);
        }
    }

    public void registerExchangeRateListener(ExchangeRateUtil.ExchangeRateListener listener) {
        mExchangeRateListeners.add(listener);
    }

    public void unregisterExchangeRateListener(ExchangeRateUtil.ExchangeRateListener listener) {
        mExchangeRateListeners.remove(listener);
    }

    public interface ExchangeRateListener {

        int ERROR_CLOUDFLARE_BLOCKED_TOR = 0;

        void onExchangeRatesUpdated();

        void onExchangeRateUpdateFailed(int error, int duration);
    }

}
