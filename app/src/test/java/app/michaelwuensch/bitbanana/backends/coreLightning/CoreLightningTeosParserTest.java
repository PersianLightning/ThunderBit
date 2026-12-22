package app.michaelwuensch.bitbanana.backends.coreLightning;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.util.List;

import app.michaelwuensch.bitbanana.models.Watchtower;

public class CoreLightningTeosParserTest {

    private static final String TOWER_ID_1 = "02aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
    private static final String TOWER_ID_2 = "03bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

    @Test
    public void parseListTowersMapJson() {
        String json = "{"
                + "\"" + TOWER_ID_1 + "\": {"
                + "  \"net_addr\": \"http://abc123.onion:9814/\","
                + "  \"available_slots\": 995,"
                + "  \"subscription_start\": 850000,"
                + "  \"subscription_expiry\": 860000,"
                + "  \"status\": \"reachable\","
                + "  \"pending_appointments\": [\"loc1\"],"
                + "  \"invalid_appointments\": []"
                + "},"
                + "\"" + TOWER_ID_2 + "\": {"
                + "  \"net_addr\": \"https://tower.example.com:9814\","
                + "  \"available_slots\": 0,"
                + "  \"subscription_start\": 840000,"
                + "  \"subscription_expiry\": 850000,"
                + "  \"status\": \"subscription_error\","
                + "  \"pending_appointments\": [\"loc2\", \"loc3\"],"
                + "  \"invalid_appointments\": [\"bad1\"]"
                + "}"
                + "}";

        JsonElement root = JsonParser.parseString(json);
        List<Watchtower> towers = CoreLightningApi.parseTeosListTowersResponse(root);

        assertEquals(2, towers.size());

        Watchtower t1 = towers.get(0).getPubKey().equals(TOWER_ID_1) ? towers.get(0) : towers.get(1);
        Watchtower t2 = towers.get(0).getPubKey().equals(TOWER_ID_2) ? towers.get(0) : towers.get(1);

        assertTrue(t1.isTeos());
        assertTrue(t1.getIsActive());
        assertEquals("reachable", t1.getTeosStatus());
        assertFalse(t1.isTeosRetryable());
        assertEquals("abc123.onion:9814", t1.getAddress().get(0));
        assertEquals(995L, t1.getAvailableSlots());
        assertEquals(850000L, t1.getSubscriptionStart());
        assertEquals(860000L, t1.getSubscriptionExpiry());
        assertEquals(-1, t1.getAppointmentsCount());
        assertEquals(1, t1.getPendingAppointmentsCount());
        assertEquals(0, t1.getInvalidAppointmentsCount());
        assertFalse(t1.hasMisbehavingProof());
        assertFalse(t1.hasNonExhaustedSessions());

        assertTrue(t2.isTeos());
        assertFalse(t2.getIsActive());
        assertEquals("subscription_error", t2.getTeosStatus());
        assertTrue(t2.isTeosRetryable());
        assertEquals("tower.example.com:9814", t2.getAddress().get(0));
        assertEquals(-1, t2.getAppointmentsCount());
        assertEquals(2, t2.getPendingAppointmentsCount());
        assertEquals(1, t2.getInvalidAppointmentsCount());
    }

    @Test
    public void parseGetTowerInfoWithAppointmentsAndAllStatuses() {
        String[] statuses = {"reachable", "temporary_unreachable", "unreachable", "subscription_error", "misbehaving"};
        boolean[] expectedActive = {true, false, false, false, false};
        boolean[] expectedRetryable = {false, false, true, true, false};

        for (int i = 0; i < statuses.length; i++) {
            boolean misbehaving = "misbehaving".equals(statuses[i]);
            String json = "{"
                    + "\"net_addr\": \"127.0.0.1:9814\","
                    + "\"available_slots\": 500,"
                    + "\"subscription_start\": 100,"
                    + "\"subscription_expiry\": 200,"
                    + "\"status\": \"" + statuses[i] + "\","
                    + "\"appointments\": {\"locA\": \"sigA\", \"locB\": \"sigB\", \"locC\": \"sigC\"},"
                    + "\"pending_appointments\": [\"locD\"],"
                    + "\"invalid_appointments\": [\"locE\", \"locF\"]"
                    + (misbehaving ? ", \"misbehaving_proof\": {\"locator\": \"locX\"}" : ", \"misbehaving_proof\": null")
                    + "}";

            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            Watchtower tower = CoreLightningApi.parseTeosTowerInfo(TOWER_ID_1, obj, true);

            assertEquals(statuses[i], tower.getTeosStatus());
            assertEquals(expectedActive[i], tower.getIsActive());
            assertEquals(expectedRetryable[i], tower.isTeosRetryable());
            assertEquals(3, tower.getAppointmentsCount());
            assertEquals(1, tower.getPendingAppointmentsCount());
            assertEquals(2, tower.getInvalidAppointmentsCount());
            assertEquals(misbehaving, tower.hasMisbehavingProof());
            assertEquals("127.0.0.1:9814", tower.getAddress().get(0));
        }
    }

    @Test
    public void buildRegisterTowerParamsAddressAndPortSplitting() {
        // .onion with port and scheme
        JsonObject p1 = CoreLightningApi.buildTeosRegisterTowerParams(TOWER_ID_1, "http://xyz123.onion:9814/");
        assertEquals(TOWER_ID_1, p1.get("tower_id").getAsString());
        assertEquals("xyz123.onion", p1.get("host").getAsString());
        assertTrue(p1.has("port"));
        assertTrue(p1.get("port").getAsJsonPrimitive().isNumber());
        assertEquals(9814, p1.get("port").getAsInt());

        // bare .onion without port (port omitted so TEOS defaults to 9814)
        JsonObject p2 = CoreLightningApi.buildTeosRegisterTowerParams(TOWER_ID_1, "xyz123.onion");
        assertEquals("xyz123.onion", p2.get("host").getAsString());
        assertFalse(p2.has("port"));

        // IPv6 with brackets and port
        JsonObject p3 = CoreLightningApi.buildTeosRegisterTowerParams(TOWER_ID_1, "[2001:db8::1]:9814");
        assertEquals("2001:db8::1", p3.get("host").getAsString());
        assertTrue(p3.has("port"));
        assertEquals(9814, p3.get("port").getAsInt());

        // IPv6 with brackets, no port
        JsonObject p4 = CoreLightningApi.buildTeosRegisterTowerParams(TOWER_ID_1, "[2001:db8::1]");
        assertEquals("2001:db8::1", p4.get("host").getAsString());
        assertFalse(p4.has("port"));

        // IPv4 with port
        JsonObject p5 = CoreLightningApi.buildTeosRegisterTowerParams(TOWER_ID_1, "192.168.1.10:9911");
        assertEquals("192.168.1.10", p5.get("host").getAsString());
        assertEquals(9911, p5.get("port").getAsInt());
    }

    @Test
    public void extractTeosMessageFromJsonPrimitiveAndObject() {
        assertEquals("Tower is reachable", CoreLightningApi.extractTeosMessage(JsonParser.parseString("\"Tower is reachable\"")));
        assertEquals("Retrying tower", CoreLightningApi.extractTeosMessage(JsonParser.parseString("{\"message\":\"Retrying tower\"}")));
    }
}
