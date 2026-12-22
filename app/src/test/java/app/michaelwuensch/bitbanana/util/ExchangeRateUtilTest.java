package app.michaelwuensch.bitbanana.util;

import static junit.framework.TestCase.assertEquals;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.stream.Collectors;

public class ExchangeRateUtilTest {

    // The exchange rate read from the endpoints is in relation to BTC.
    // Internally we use Milli Satoshis. That's why a received rate of 1.0 has to equal 1E-11 after parsing.

    @Test
    public void parseMempoolResponse() throws JSONException {
        JSONObject in = new JSONObject(readStringFromFile("exchange_rate_mempool_response.json"));
        JSONObject out = ExchangeRateUtil.getInstance().parseMempoolResponse(in);

        assertEquals(2, out.length());
        assertEquals(1E-11, out.getJSONObject("USD").getDouble("rate"));
    }

    @Test
    public void parseMempoolResponseFractionalRate() throws JSONException {
        JSONObject in = new JSONObject("{\"time\": 1700000000, \"USD\": 0.5, \"EUR\": 0.42}");
        JSONObject out = ExchangeRateUtil.getInstance().parseMempoolResponse(in);

        assertEquals(2, out.length());
        assertEquals(0.5E-11, out.getJSONObject("USD").getDouble("rate"), 1E-18);
        assertEquals(0.42E-11, out.getJSONObject("EUR").getDouble("rate"), 1E-18);
    }

    private String readStringFromFile(String filename) {
        InputStream inputstream = this.getClass().getClassLoader().getResourceAsStream(filename);
        return new BufferedReader(new InputStreamReader(inputstream))
                .lines().collect(Collectors.joining("\n"));
    }

}