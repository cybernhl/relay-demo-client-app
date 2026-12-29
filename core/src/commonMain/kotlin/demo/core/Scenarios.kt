package demo.core

/** Common app flows + weird request/respond shapes to try end to end. */
data class Scenario(val name: String, val plain: String, val note: String)

object Scenarios {
    val all: List<Scenario> = listOf(
        Scenario("登入帳密", "{\"action\":\"login\",\"account\":\"sit@example.com\",\"password\":\"P@ss w0rd!中文\"}",
            "明碼帳密 → server 加密 → 自動 post → 加密 respond → 解密拿 access_token"),
        Scenario("註冊", "{\"action\":\"register\",\"account\":\"new@example.com\",\"password\":\"x\",\"nickname\":\"毛毛😀\"}",
            "unicode nickname"),
        Scenario("OTP 驗證", "{\"action\":\"otp\",\"verify_code\":\"012345\",\"phone\":\"+886900000000\"}",
            "前導零不可被吃掉"),
        Scenario("付款", "{\"action\":\"payment\",\"amount\":100.00,\"currency\":\"TWD\",\"items\":[{\"id\":1,\"qty\":2}]}",
            "金額小數格式，respond 給 receipt"),
        Scenario("Refresh token", "{\"action\":\"refresh\",\"refresh_token\":\"rt-abc.def.ghi\"}",
            "respond 換新 access_token"),
        Scenario("查詢訂單（中文+emoji）", "{\"action\":\"orders\",\"keyword\":\"珍珠奶茶🧋\",\"page\":1}",
            "CJK + emoji roundtrip"),
        Scenario("GraphQL", "{\"query\":\"query { me { id name } }\",\"variables\":{\"id\":\"42\"}}",
            "巢狀引號"),
        Scenario("怪異：超長字串", "{\"action\":\"note\",\"text\":\"" + "長".repeat(2000) + "\"}",
            "2000 字，keystream 跨多 block"),
        Scenario("怪異：空值/null/邊界數字", "{\"a\":\"\",\"b\":null,\"c\":0,\"d\":-0.0,\"e\":1e400,\"f\":9007199254740993}",
            "JSON 邊界值原樣保留（字串層）"),
        Scenario("怪異：注入形狀字串", "{\"action\":\"search\",\"q\":\"'; DROP TABLE users; -- <script>alert(1)</script>\"}",
            "只是 payload，不執行；檢查跳脫"),
        Scenario("怪異：控制字元與換行", "{\"action\":\"msg\",\"text\":\"line1\\nline2\\ttab\\u0001end\"}",
            "escape 往返"),
        Scenario("怪異：RTL + 組合字元", "{\"action\":\"profile\",\"name\":\"e\u0301 \u05e9\u05dc\u05d5\u05dd \u202eabc\"}",
            "bidi/組合字元不損壞"),
        Scenario("上傳 metadata（base64）", "{\"action\":\"upload\",\"filename\":\"a b.png\",\"data_b64\":\"iVBORw0KGgo=\"}",
            "二進位走 base64"),
        Scenario("裝置資訊", "{\"action\":\"device\",\"model\":\"Pixel 8\",\"os\":\"Android 15\",\"app_version\":\"1.2.3\"}",
            "常見 app 上報"),
    )
}
