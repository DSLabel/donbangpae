package com.dslabel.donbangpae.data

/**
 * 구독 서비스 사전.
 *
 * 각 항목은 ① 결제 문자에서 알아볼 별칭 ② 공식 해지 주소 ③ 3단계 해지 가이드를 가진다.
 * 가격은 "대표 요금"(2026년 기준 공개 요금, 부가세 포함)으로, 실제 청구액은 요금제마다 다르다.
 */
data class CatalogEntry(
    val id: String,
    val name: String,
    val category: String,
    val aliases: List<String>,
    val cancelUrl: String,
    val steps: List<String>,
    val playManaged: Boolean,
    val priceHint: Int?,
    val note: String = ""
)

object SubscriptionCatalog {

    /** Google Play 정기결제 관리 화면 — 스토어로 결제하는 구독은 여기서 한 번에 끊는다. */
    const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"

    private fun entry(
        id: String,
        name: String,
        category: String,
        aliases: List<String>,
        cancelUrl: String,
        playManaged: Boolean = false,
        priceHint: Int? = null,
        note: String = "",
        steps: List<String>
    ) = CatalogEntry(id, name, category, aliases, cancelUrl, steps, playManaged, priceHint, note)

    val all: List<CatalogEntry> = listOf(
        entry(
            id = "youtube_premium", name = "유튜브 프리미엄", category = "동영상",
            aliases = listOf("유튜브프리미엄", "유튜브 프리미엄", "유튜브", "youtube premium", "youtube"),
            cancelUrl = "https://www.youtube.com/paid_memberships", priceHint = 14_900,
            steps = listOf(
                "youtube.com 에 로그인하고 오른쪽 위 프로필 사진을 누릅니다.",
                "'구매 항목 및 멤버십'에서 YouTube Premium 오른쪽 '관리'를 누릅니다.",
                "'멤버십 취소'를 누르고 확인 화면에서 '예, 멤버십 취소'를 고릅니다."
            )
        ),
        entry(
            id = "youtube_music", name = "유튜브 뮤직", category = "음악",
            aliases = listOf("유튜브뮤직", "유튜브 뮤직", "youtube music", "youtube music premium"),
            cancelUrl = "https://www.youtube.com/paid_memberships", priceHint = 8_690,
            note = "유튜브 프리미엄과 같은 결제로 묶여 있으면 프리미엄 해지 시 함께 끝납니다.",
            steps = listOf(
                "youtube.com 에 로그인하고 프로필 사진을 누릅니다.",
                "'구매 항목 및 멤버십'에서 YouTube Music Premium '관리'를 누릅니다.",
                "'멤버십 취소'를 눌러 해지를 확정합니다."
            )
        ),
        entry(
            id = "netflix", name = "넷플릭스", category = "동영상",
            aliases = listOf("넷플릭스", "netflix"),
            cancelUrl = "https://www.netflix.com/cancelplan", priceHint = 17_000,
            steps = listOf(
                "netflix.com 에 로그인하고 오른쪽 위 프로필을 눌러 '계정'으로 들어갑니다.",
                "'멤버십' 항목에서 '멤버십 해지'를 누릅니다.",
                "해지 사유를 고르고 '해지 완료'를 누른 뒤 확인 메일을 받습니다."
            )
        ),
        entry(
            id = "disney_plus", name = "디즈니+", category = "동영상",
            aliases = listOf("디즈니+", "디즈니 플러스", "disney+", "disney plus", "디즈니플러스"),
            cancelUrl = "https://www.disneyplus.com/account", priceHint = 9_900,
            playManaged = true,
            steps = listOf(
                "disneyplus.com 에 로그인하고 프로필 > '계정'을 엽니다.",
                "'구독'에서 '구독 취소'를 누릅니다.",
                "안내에 따라 사유를 고르고 취소를 확정합니다."
            )
        ),
        entry(
            id = "tving", name = "티빙", category = "동영상",
            aliases = listOf("티빙", "tving"),
            cancelUrl = "https://www.tving.com/", priceHint = 13_900, playManaged = true,
            steps = listOf(
                "tving.com 에 로그인하고 오른쪽 위 프로필 > '이용권/결제'로 갑니다.",
                "'이용 중인 상품'에서 '해지 신청'을 누릅니다.",
                "남은 기간과 환불 규정을 확인하고 해지를 확정합니다."
            )
        ),
        entry(
            id = "wavve", name = "웨이브", category = "동영상",
            aliases = listOf("웨이브", "wavve"),
            cancelUrl = "https://www.wavve.com/", priceHint = 13_900, playManaged = true,
            steps = listOf(
                "wavve.com 에 로그인하고 'MY' > '이용권 관리'로 갑니다.",
                "이용 중인 상품의 '해지하기'를 누릅니다.",
                "해지 사유를 고르고 '해지 신청 완료'를 확인합니다."
            )
        ),
        entry(
            id = "watcha", name = "왓챠", category = "동영상",
            aliases = listOf("왓챠", "watcha"),
            cancelUrl = "https://watcha.com/", priceHint = 12_900, playManaged = true,
            steps = listOf(
                "watcha.com 에 로그인하고 '프로필' > '이용권'으로 갑니다.",
                "'정기 이용권 해지'를 누릅니다.",
                "해지 안내를 확인하고 '해지하기'를 누릅니다."
            )
        ),
        entry(
            id = "coupang_wow", name = "쿠팡 와우 멤버십", category = "쇼핑·멤버십",
            aliases = listOf("쿠팡와우", "쿠팡 와우", "와우멤버십", "와우 멤버십", "coupang wow"),
            cancelUrl = "https://www.coupang.com/", priceHint = 4_990,
            steps = listOf(
                "coupang.com 에 로그인하고 '마이쿠팡' > '와우 멤버십'으로 갑니다.",
                "멤버십 상세에서 '와우 멤버십 해지'를 누릅니다.",
                "안내를 확인하고 '해지하기'를 눌러 확정합니다."
            )
        ),
        entry(
            id = "naver_plus", name = "네이버플러스 멤버십", category = "쇼핑·멤버십",
            aliases = listOf("네이버플러스", "네이버 플러스", "네이버플러스멤버십", "naver plus"),
            cancelUrl = "https://nid.naver.com/membership/", priceHint = 4_900,
            steps = listOf(
                "네이버에 로그인하고 'MY' > '네이버플러스 멤버십'으로 갑니다.",
                "'멤버십 해지'를 누릅니다.",
                "남은 혜택과 환불 안내를 확인하고 해지를 확정합니다."
            )
        ),
        entry(
            id = "melon", name = "멜론", category = "음악",
            aliases = listOf("멜론", "melon", "멜론 스트리밍"),
            cancelUrl = "https://www.melon.com/", priceHint = 10_900,
            steps = listOf(
                "melon.com 에 로그인하고 '마이뮤직' > '이용권/캐시'로 갑니다.",
                "'이용권 해지'를 누릅니다.",
                "정기결제 해지 안내를 확인하고 '해지 신청'을 누릅니다."
            )
        ),
        entry(
            id = "genie", name = "지니뮤직", category = "음악",
            aliases = listOf("지니뮤직", "지니", "genie"),
            cancelUrl = "https://www.genie.co.kr/", priceHint = 8_000,
            steps = listOf(
                "genie.co.kr 에 로그인하고 'MY' > '이용권'으로 갑니다.",
                "이용 중인 정기이용권의 '해지'를 누릅니다.",
                "해지 사유를 고르고 확인을 누릅니다."
            )
        ),
        entry(
            id = "flo", name = "FLO", category = "음악",
            aliases = listOf("플로", "flo", "flo 음악"),
            cancelUrl = "https://www.music-flo.com/", priceHint = 10_900,
            steps = listOf(
                "music-flo.com 에 로그인하고 'MY' > '이용권'으로 갑니다.",
                "'정기 결제 해지'를 누릅니다.",
                "해지 안내를 확인하고 확정합니다."
            )
        ),
        entry(
            id = "spotify", name = "스포티파이", category = "음악",
            aliases = listOf("스포티파이", "spotify", "spotify premium"),
            cancelUrl = "https://www.spotify.com/account/subscription/", priceHint = 10_900,
            playManaged = true,
            steps = listOf(
                "spotify.com/account 에 로그인합니다.",
                "'사용 가능한 요금제'에서 'Premium 취소'를 누릅니다.",
                "안내에 따라 취소를 확정하고 확인 메일을 받습니다."
            )
        ),
        entry(
            id = "apple_music", name = "애플뮤직", category = "음악",
            aliases = listOf("애플뮤직", "애플 뮤직", "apple music"),
            cancelUrl = "https://music.apple.com/account", priceHint = 8_900,
            steps = listOf(
                "아이폰 '설정' 앱에서 맨 위 Apple ID를 누릅니다.",
                "'구독'에서 Apple Music을 고릅니다.",
                "'구독 취소'를 눌러 확정합니다(기간이 끝날 때까지는 계속 들을 수 있습니다)."
            )
        ),
        entry(
            id = "icloud", name = "iCloud+", category = "AI·클라우드",
            aliases = listOf("아이클라우드", "icloud", "icloud+"),
            cancelUrl = "https://www.icloud.com/settings/", priceHint = 3_300,
            steps = listOf(
                "아이폰 '설정' 앱에서 Apple ID를 누르고 'iCloud'로 갑니다.",
                "'저장 공간 관리' > '요금제 변경'을 누릅니다.",
                "무료 5GB 요금제를 선택해 유료 요금제를 내립니다."
            )
        ),
        entry(
            id = "google_one", name = "Google One", category = "AI·클라우드",
            aliases = listOf("구글원", "구글 원", "google one"),
            cancelUrl = "https://one.google.com/settings", priceHint = 2_400, playManaged = true,
            steps = listOf(
                "one.google.com 에 로그인합니다.",
                "설정(톱니바퀴) > '멤버십 취소'를 누릅니다.",
                "안내를 확인하고 '멤버십 취소'를 확정합니다."
            )
        ),
        entry(
            id = "chatgpt", name = "ChatGPT Plus", category = "AI·클라우드",
            aliases = listOf("챗gpt", "chatgpt", "챗지피티", "openai", "오픈ai", "chatgpt plus"),
            cancelUrl = "https://chatgpt.com/#settings/Subscription", priceHint = 28_000,
            note = "달러 결제라 카드사 환율에 따라 청구액이 달라집니다.",
            steps = listOf(
                "chatgpt.com 에 로그인하고 오른쪽 아래 프로필 > '설정'을 누릅니다.",
                "'구독'에서 '구독 취소'를 누릅니다.",
                "안내를 확인하고 취소를 확정합니다(기간 끝까지 사용 가능)."
            )
        ),
        entry(
            id = "claude", name = "Claude Pro", category = "AI·클라우드",
            aliases = listOf("클로드", "claude", "anthropic", "claude pro"),
            cancelUrl = "https://claude.ai/settings/billing", priceHint = 30_000,
            note = "달러 결제라 카드사 환율에 따라 청구액이 달라집니다.",
            steps = listOf(
                "claude.ai 에 로그인하고 왼쪽 아래 이름 > 'Settings'를 누릅니다.",
                "'Billing' 탭에서 'Cancel subscription'을 누릅니다.",
                "안내를 확인하고 취소를 확정합니다."
            )
        ),
        entry(
            id = "millie", name = "밀리의 서재", category = "생활",
            aliases = listOf("밀리의서재", "밀리", "millie"),
            cancelUrl = "https://www.millie.co.kr/", priceHint = 9_900,
            steps = listOf(
                "millie.co.kr 에 로그인하고 '마이페이지' > '이용권'으로 갑니다.",
                "'정기구독 해지'를 누릅니다.",
                "해지 안내를 확인하고 확정합니다."
            )
        ),
        entry(
            id = "ridi", name = "리디 셀렉트", category = "생활",
            aliases = listOf("리디셀렉트", "리디", "ridi"),
            cancelUrl = "https://ridibooks.com/", priceHint = 4_900,
            steps = listOf(
                "ridibooks.com 에 로그인하고 '내 정보' > '리디셀렉트'로 갑니다.",
                "'구독 해지'를 누릅니다.",
                "안내를 확인하고 해지를 확정합니다."
            )
        ),
        entry(
            id = "baemin_club", name = "배민클럽", category = "생활",
            aliases = listOf("배민클럽", "배달의민족", "배민"),
            cancelUrl = "https://www.baemin.com/", priceHint = 3_990,
            steps = listOf(
                "배민 앱에서 'MY 배민' > '배민클럽'으로 갑니다.",
                "'배민클럽 해지'를 누릅니다.",
                "혜택 종료 안내를 확인하고 해지를 확정합니다."
            )
        ),
        entry(
            id = "kakao_t", name = "카카오 T", category = "생활",
            aliases = listOf("카카오t", "카카오 t", "카카오택시", "kakaot"),
            cancelUrl = "https://www.kakaomobility.com/", priceHint = null,
            steps = listOf(
                "카카오 T 앱에서 '전체' > '카카오 T 이용권'으로 갑니다.",
                "이용 중인 패스의 '해지'를 누릅니다.",
                "안내를 확인하고 해지를 확정합니다."
            )
        ),
        entry(
            id = "skt_addon", name = "SKT 부가서비스", category = "통신",
            aliases = listOf("skt", "t월드", "tworld", "sk텔레콤", "skt 부가"),
            cancelUrl = "https://www.tworld.co.kr/", priceHint = null,
            note = "통신사 부가서비스는 'T월드' 앱 > 요금/서비스 > 부가서비스에서 바로 해지됩니다.",
            steps = listOf(
                "T월드 앱 또는 tworld.co.kr 에 로그인합니다.",
                "'요금/서비스' > '부가서비스'에서 이용 중인 서비스를 고릅니다.",
                "'해지'를 누르고 확인 문자를 받습니다."
            )
        ),
        entry(
            id = "kt_addon", name = "KT 부가서비스", category = "통신",
            aliases = listOf("kt", "kt닷컴", "kt 부가", "올레"),
            cancelUrl = "https://www.kt.com/", priceHint = null,
            steps = listOf(
                "'마이 KT' 앱 또는 kt.com 에 로그인합니다.",
                "'요금/서비스' > '부가서비스'에서 이용 중인 서비스를 고릅니다.",
                "'해지하기'를 눌러 해지를 확정합니다."
            )
        ),
        entry(
            id = "lgu_addon", name = "LG U+ 부가서비스", category = "통신",
            aliases = listOf("lgu+", "lg u+", "유플러스", "lguplus", "lg유플러스"),
            cancelUrl = "https://www.lguplus.com/", priceHint = null,
            steps = listOf(
                "'U+ 고객센터' 앱 또는 lguplus.com 에 로그인합니다.",
                "'요금/서비스' > '부가서비스'에서 이용 중인 서비스를 고릅니다.",
                "'해지 신청'을 눌러 확정합니다."
            )
        ),
        entry(
            id = "duolingo", name = "듀오링고 Super", category = "생활",
            aliases = listOf("듀오링고", "duolingo"),
            cancelUrl = "https://www.duolingo.com/settings/billing", priceHint = 9_900,
            playManaged = true,
            steps = listOf(
                "duolingo.com 에 로그인하고 프로필 > 'Settings'를 누릅니다.",
                "'Billing'에서 'Cancel subscription'을 누릅니다.",
                "안내를 확인하고 취소를 확정합니다."
            )
        ),
        entry(
            id = "canva", name = "Canva Pro", category = "생활",
            aliases = listOf("캔바", "canva", "canva pro"),
            cancelUrl = "https://www.canva.com/settings/billing", priceHint = 14_900,
            playManaged = true,
            steps = listOf(
                "canva.com 에 로그인하고 '설정' > '결제 및 요금제'로 갑니다.",
                "'요금제 취소'를 누릅니다.",
                "안내를 확인하고 취소를 확정합니다."
            )
        )
    )

    private val byId: Map<String, CatalogEntry> = all.associateBy { it.id }

    /** 별칭을 길이 내림차순으로 정렬한 색인 — "유튜브 뮤직"이 "유튜브"보다 먼저 잡히게 한다. */
    private val aliasIndex: List<Pair<String, CatalogEntry>> = all
        .flatMap { entry -> entry.aliases.map { alias -> alias.lowercase().replace(" ", "") to entry } }
        .sortedByDescending { (alias, _) -> alias.length }

    fun byId(id: String?): CatalogEntry? = id?.let { byId[it] }

    /** 문자 본문에서 서비스 하나를 찾는다. 가장 길게 일치하는 별칭이 이긴다. */
    fun match(text: String): CatalogEntry? {
        val normalized = text.lowercase().replace(" ", "")
        return aliasIndex.firstOrNull { (alias, _) -> normalized.contains(alias) }?.second
    }

    fun popular(): List<CatalogEntry> = all.filter { it.priceHint != null }.sortedByDescending { it.priceHint }
}
