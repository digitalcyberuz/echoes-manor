package com.example.echoesmanor.game

object GameCatalog {
  val items: List<ItemDef> = listOf(
    // Generators
    ItemDef(
      id = "gen_botany",
      chain = ItemChain.GENERATOR,
      level = 1,
      maxLevel = 1,
      name = LocalizedText("Bog' qutisi", "Botany Crate"),
      description = LocalizedText(
        "Ikki marta bosing: urug' va ko'chatlar chiqaradi (1 ⚡).",
        "Double-tap to spawn garden seeds & sprouts (1 ⚡).",
      ),
      emoji = "🪴",
      sellValue = 0,
      spawnsChain = ItemChain.BOTANY,
    ),
    ItemDef(
      id = "gen_workshop",
      chain = ItemChain.GENERATOR,
      level = 1,
      maxLevel = 1,
      name = LocalizedText("Usta sandig'i", "Artisan Toolbox"),
      description = LocalizedText(
        "Ikki marta bosing: ta'mir asboblari chiqaradi (1 ⚡).",
        "Double-tap to spawn crafting tools (1 ⚡).",
      ),
      emoji = "🧰",
      sellValue = 0,
      spawnsChain = ItemChain.WORKSHOP,
    ),
    ItemDef(
      id = "gen_kitchen",
      chain = ItemChain.GENERATOR,
      level = 1,
      maxLevel = 1,
      name = LocalizedText("Samovar choynagi", "Teacup Kettle"),
      description = LocalizedText(
        "Ikki marta bosing: shirin choy va pishiriq chiqaradi (1 ⚡).",
        "Double-tap to brew tea & pastries (1 ⚡).",
      ),
      emoji = "🫖",
      sellValue = 0,
      spawnsChain = ItemChain.KITCHEN,
    ),

    // Botany chain (1..6)
    ItemDef(
      id = "bot_1",
      chain = ItemChain.BOTANY,
      level = 1,
      maxLevel = 6,
      name = LocalizedText("Qadimiy urug'", "Heirloom Seed"),
      description = LocalizedText("Birlashtiring: ko'chatga aylanadi.", "Merge two to grow a sprout."),
      emoji = "🌱",
      sellValue = 2,
      nextItemId = "bot_2",
    ),
    ItemDef(
      id = "bot_2",
      chain = ItemChain.BOTANY,
      level = 2,
      maxLevel = 6,
      name = LocalizedText("Yashil novda", "Dew Sprout"),
      description = LocalizedText("Birlashtiring: g'uncha ochiladi.", "Merge two to form a flower bud."),
      emoji = "🌿",
      sellValue = 4,
      nextItemId = "bot_3",
    ),
    ItemDef(
      id = "bot_3",
      chain = ItemChain.BOTANY,
      level = 3,
      maxLevel = 6,
      name = LocalizedText("Shudring g'uncha", "Dewdrop Bud"),
      description = LocalizedText("Birlashtiring: lola gullaydi.", "Merge two to bloom a tulip."),
      emoji = "🌷",
      sellValue = 8,
      nextItemId = "bot_4",
    ),
    ItemDef(
      id = "bot_4",
      chain = ItemChain.BOTANY,
      level = 4,
      maxLevel = 6,
      name = LocalizedText("Baxmal atirgul", "Velvet Rose"),
      description = LocalizedText("Birlashtiring: gulzor guldastasi.", "Merge two into a royal bouquet."),
      emoji = "🌹",
      sellValue = 16,
      nextItemId = "bot_5",
    ),
    ItemDef(
      id = "bot_5",
      chain = ItemChain.BOTANY,
      level = 5,
      maxLevel = 6,
      name = LocalizedText("Saroy guldastasi", "Manor Bouquet"),
      description = LocalizedText("Birlashtiring: Oltin daraxt paydo bo'ladi.", "Merge two to awaken the Golden Tree."),
      emoji = "💐",
      sellValue = 32,
      nextItemId = "bot_6",
    ),
    ItemDef(
      id = "bot_6",
      chain = ItemChain.BOTANY,
      level = 6,
      maxLevel = 6,
      name = LocalizedText("Oltin chinor", "Golden Tree"),
      description = LocalizedText("Bog'dagi eng noyob xazina!", "The rarest living treasure of the manor!"),
      emoji = "🌳",
      sellValue = 64,
    ),

    // Workshop chain (1..6)
    ItemDef(
      id = "work_1",
      chain = ItemChain.WORKSHOP,
      level = 1,
      maxLevel = 6,
      name = LocalizedText("Sayqal tosh", "River Pebble"),
      description = LocalizedText("Birlashtiring: temir iskana yasang.", "Merge two to craft an iron chisel."),
      emoji = "🪨",
      sellValue = 2,
      nextItemId = "work_2",
    ),
    ItemDef(
      id = "work_2",
      chain = ItemChain.WORKSHOP,
      level = 2,
      maxLevel = 6,
      name = LocalizedText("Usta iskanasi", "Iron Chisel"),
      description = LocalizedText("Birlashtiring: og'ir bolg'a yasang.", "Merge two to forge a sturdy hammer."),
      emoji = "🪛",
      sellValue = 4,
      nextItemId = "work_3",
    ),
    ItemDef(
      id = "work_3",
      chain = ItemChain.WORKSHOP,
      level = 3,
      maxLevel = 6,
      name = LocalizedText("Mis bolg'a", "Brass Hammer"),
      description = LocalizedText("Birlashtiring: me'mor chizmasi.", "Merge two to reveal an architect's blueprint."),
      emoji = "🔨",
      sellValue = 8,
      nextItemId = "work_4",
    ),
    ItemDef(
      id = "work_4",
      chain = ItemChain.WORKSHOP,
      level = 4,
      maxLevel = 6,
      name = LocalizedText("Saroy chizmasi", "Manor Blueprint"),
      description = LocalizedText("Birlashtiring: mis fonus yasang.", "Merge two to build a copper lantern."),
      emoji = "📐",
      sellValue = 16,
      nextItemId = "work_5",
    ),
    ItemDef(
      id = "work_5",
      chain = ItemChain.WORKSHOP,
      level = 5,
      maxLevel = 6,
      name = LocalizedText("Mis fonus", "Copper Lantern"),
      description = LocalizedText("Birlashtiring: Yulduzli soat yaratiladi.", "Merge two to assemble the Starlight Clock."),
      emoji = "🏮",
      sellValue = 32,
      nextItemId = "work_6",
    ),
    ItemDef(
      id = "work_6",
      chain = ItemChain.WORKSHOP,
      level = 6,
      maxLevel = 6,
      name = LocalizedText("Yulduzli soat", "Starlight Clock"),
      description = LocalizedText("Saroy vaqtini qayta uyg'otuvchi mexanizm.", "An heirloom timepiece that awakens the manor."),
      emoji = "🕰️",
      sellValue = 64,
    ),

    // Kitchen chain (1..6)
    ItemDef(
      id = "kit_1",
      chain = ItemChain.KITCHEN,
      level = 1,
      maxLevel = 6,
      name = LocalizedText("Yalpiz bargi", "Mint Tea Leaf"),
      description = LocalizedText("Birlashtiring: issiq choy damlang.", "Merge two to steep a warm cup of tea."),
      emoji = "🍃",
      sellValue = 2,
      nextItemId = "kit_2",
    ),
    ItemDef(
      id = "kit_2",
      chain = ItemChain.KITCHEN,
      level = 2,
      maxLevel = 6,
      name = LocalizedText("Issiq piyola", "Warm Teacup"),
      description = LocalizedText("Birlashtiring: asal bulochka.", "Merge two to bake a honey scone."),
      emoji = "🍵",
      sellValue = 4,
      nextItemId = "kit_3",
    ),
    ItemDef(
      id = "kit_3",
      chain = ItemChain.KITCHEN,
      level = 3,
      maxLevel = 6,
      name = LocalizedText("Asal bulochka", "Honey Scone"),
      description = LocalizedText("Birlashtiring: rezavorli pirog.", "Merge two to bake a berry tart."),
      emoji = "🥐",
      sellValue = 8,
      nextItemId = "kit_4",
    ),
    ItemDef(
      id = "kit_4",
      chain = ItemChain.KITCHEN,
      level = 4,
      maxLevel = 6,
      name = LocalizedText("Rezavorli tort", "Berry Tart"),
      description = LocalizedText("Birlashtiring: choy bazmi dasturxoni.", "Merge two to prepare a garden tea set."),
      emoji = "🥧",
      sellValue = 16,
      nextItemId = "kit_5",
    ),
    ItemDef(
      id = "kit_5",
      chain = ItemChain.KITCHEN,
      level = 5,
      maxLevel = 6,
      name = LocalizedText("Bog' dasturxoni", "Garden Tea Set"),
      description = LocalizedText("Birlashtiring: Shohona ziyofat!", "Merge two to serve the Royal Feast!"),
      emoji = "🧁",
      sellValue = 32,
      nextItemId = "kit_6",
    ),
    ItemDef(
      id = "kit_6",
      chain = ItemChain.KITCHEN,
      level = 6,
      maxLevel = 6,
      name = LocalizedText("Shohona ziyofat", "Royal Feast"),
      description = LocalizedText("Butun saroyni jamlaydigan dasturxon.", "A grand banquet worthy of the whole manor."),
      emoji = "🎂",
      sellValue = 64,
    ),

    // Collectible Rewards
    ItemDef(
      id = "coin_1",
      chain = ItemChain.REWARD,
      level = 1,
      maxLevel = 3,
      name = LocalizedText("Mis tanga", "Bronze Coin"),
      description = LocalizedText("Yig'ish uchun 2 marta bosing yoki birlashtiring (+5 🪙).", "Double-tap to collect (+5 🪙) or merge for more."),
      emoji = "🪙",
      sellValue = 5,
      rewardKind = RewardKind.COINS,
      rewardAmount = 5,
      nextItemId = "coin_2",
    ),
    ItemDef(
      id = "coin_2",
      chain = ItemChain.REWARD,
      level = 2,
      maxLevel = 3,
      name = LocalizedText("Tanga xaltasi", "Coin Pouch"),
      description = LocalizedText("Yig'ish uchun 2 marta bosing (+15 🪙).", "Double-tap to collect (+15 🪙) or merge."),
      emoji = "💰",
      sellValue = 15,
      rewardKind = RewardKind.COINS,
      rewardAmount = 15,
      nextItemId = "coin_3",
    ),
    ItemDef(
      id = "coin_3",
      chain = ItemChain.REWARD,
      level = 3,
      maxLevel = 3,
      name = LocalizedText("Oltin sandiqcha", "Gold Chest"),
      description = LocalizedText("Yig'ish uchun 2 marta bosing (+40 🪙).", "Double-tap to collect (+40 🪙)."),
      emoji = "👑",
      sellValue = 40,
      rewardKind = RewardKind.COINS,
      rewardAmount = 40,
    ),
    ItemDef(
      id = "energy_1",
      chain = ItemChain.REWARD,
      level = 1,
      maxLevel = 2,
      name = LocalizedText("Kuch uchquni", "Energy Spark"),
      description = LocalizedText("Yig'ish uchun 2 marta bosing (+8 ⚡).", "Double-tap to collect (+8 ⚡) or merge."),
      emoji = "⚡",
      sellValue = 4,
      rewardKind = RewardKind.ENERGY,
      rewardAmount = 8,
      nextItemId = "energy_2",
    ),
    ItemDef(
      id = "energy_2",
      chain = ItemChain.REWARD,
      level = 2,
      maxLevel = 2,
      name = LocalizedText("Quvvat shari", "Energy Orb"),
      description = LocalizedText("Yig'ish uchun 2 marta bosing (+22 ⚡).", "Double-tap to collect (+22 ⚡)."),
      emoji = "🔋",
      sellValue = 10,
      rewardKind = RewardKind.ENERGY,
      rewardAmount = 22,
    ),
    ItemDef(
      id = "star_1",
      chain = ItemChain.REWARD,
      level = 1,
      maxLevel = 2,
      name = LocalizedText("Yulduz parchasi", "Star Shard"),
      description = LocalizedText("Yig'ish uchun 2 marta bosing (+1 ⭐).", "Double-tap to collect (+1 ⭐) or merge."),
      emoji = "✨",
      sellValue = 5,
      rewardKind = RewardKind.STARS,
      rewardAmount = 1,
      nextItemId = "star_2",
    ),
    ItemDef(
      id = "star_2",
      chain = ItemChain.REWARD,
      level = 2,
      maxLevel = 2,
      name = LocalizedText("Hikoya yulduzi", "Story Star"),
      description = LocalizedText("Yig'ish uchun 2 marta bosing (+3 ⭐).", "Double-tap to collect (+3 ⭐)."),
      emoji = "⭐",
      sellValue = 15,
      rewardKind = RewardKind.STARS,
      rewardAmount = 3,
    ),
  )

  private val itemsById: Map<String, ItemDef> = items.associateBy { it.id }

  fun item(id: String): ItemDef =
    itemsById[id] ?: error("Unknown item id: $id")

  fun findItemOrNull(id: String?): ItemDef? = id?.let(itemsById::get)

  val chapters: List<StoryChapter> = listOf(
    StoryChapter(
      index = 0,
      title = LocalizedText("1-bob: Unutilgan Darvoza", "Chapter 1: The Overgrown Gate"),
      subtitle = LocalizedText(
        "Qadimiy saroyga kirish yo'lini oching",
        "Clear the vines and light the entrance",
      ),
      iconEmoji = "🚪",
      accentColorHex = 0xFF4B7F52,
    ),
    StoryChapter(
      index = 1,
      title = LocalizedText("2-bob: Quyoshli Issiqxona", "Chapter 2: The Sunlit Conservatory"),
      subtitle = LocalizedText(
        "Shisha gumbazni tiklang va choy damlang",
        "Restore the glass dome and brew welcome tea",
      ),
      iconEmoji = "🌿",
      accentColorHex = 0xFF2D8A6E,
    ),
    StoryChapter(
      index = 2,
      title = LocalizedText("3-bob: Soatsoz Xonasi", "Chapter 3: The Clockwork Study"),
      subtitle = LocalizedText(
        "Maxfiy chizmalar va soat sirini oching",
        "Uncover the blueprints and wind the grand clock",
      ),
      iconEmoji = "🕰️",
      accentColorHex = 0xFFB06D2D,
    ),
    StoryChapter(
      index = 3,
      title = LocalizedText("4-bob: Yulduzli Ayvon", "Chapter 4: The Starlight Terrace"),
      subtitle = LocalizedText(
        "Oltin daraxtni uyg'oting va ziyofat bering",
        "Awaken the Golden Tree and host the reunion",
      ),
      iconEmoji = "🌟",
      accentColorHex = 0xFF7A5195,
    ),
  )

  val restorationTasks: List<RestorationTask> = listOf(
    // Chapter 0
    RestorationTask(
      id = "task_1_1",
      chapterIndex = 0,
      orderInChapter = 0,
      title = LocalizedText("Chirmovuqni tozalash", "Clear the Gate Ivy"),
      description = LocalizedText(
        "Temir darvozani qoplagan qalin chirmovuqlarni qirqib tashlang.",
        "Trim the thick ivy covering the wrought-iron entrance gate.",
      ),
      starCost = 1,
      rewardCoins = 20,
      rewardEnergy = 10,
      dialogueSpeaker = LocalizedText("Buvijon Klara", "Grandma Clara"),
      dialogueEmoji = "👵",
      dialogueLines = listOf(
        LocalizedText(
          "Qara, bolam! Bu darvoza ortida bobongning eng chiroyli bog'i yashiringan.",
          "Look closely! Behind these rusty gates lies your grandfather's beloved garden.",
        ),
        LocalizedText(
          "Buyumlarni birlashtirib buyurtmalarni bajarsak, butun saroyni qaytadan jonlantiramiz!",
          "Keep merging items and fulfilling orders — together we'll bring Echoes Manor back to life!",
        ),
      ),
    ),
    RestorationTask(
      id = "task_1_2",
      chapterIndex = 0,
      orderInChapter = 1,
      title = LocalizedText("Darvoza fonuslarini yoqish", "Relight Gate Lanterns"),
      description = LocalizedText(
        "Kirish yo'lagidagi ikki mis fonusni ta'mirlab yoqing.",
        "Repair and relight the twin copper lanterns beside the path.",
      ),
      starCost = 2,
      rewardCoins = 30,
      rewardEnergy = 12,
      dialogueSpeaker = LocalizedText("Usta Lukas", "Lukas the Carpenter"),
      dialogueEmoji = "🧑‍🔧",
      dialogueLines = listOf(
        LocalizedText(
          "Yangi mis chiroqlar bilan yo'lak xuddi avvalgidek iliq nur sochdi!",
          "With fresh copper glass, the pathway glows warm just like the old days!",
        ),
        LocalizedText(
          "Oshxona tomonda qadimiy samovar topdim — yana ozgina yordam bersangiz, uni bog'ga olib chiqamiz.",
          "I spotted an antique teacup kettle inside — finish this chapter and I'll bring it to your board!",
        ),
      ),
    ),
    RestorationTask(
      id = "task_1_3",
      chapterIndex = 0,
      orderInChapter = 2,
      title = LocalizedText("Kirish gulzorini bezash", "Plant Welcome Roses"),
      description = LocalizedText(
        "Yo'lak bo'ylab baxmal atirgullar eking va issiqxonani oching.",
        "Plant velvet roses along the walkway and unlock the Teacup Kettle.",
      ),
      starCost = 2,
      rewardCoins = 45,
      rewardEnergy = 20,
      unlockItemId = "gen_kitchen",
      dialogueSpeaker = LocalizedText("Botanik Mira", "Mira the Botanist"),
      dialogueEmoji = "👩‍🌾",
      dialogueLines = listOf(
        LocalizedText(
          "Atirgullar darhol hid taratdi! Endi bizga choy tayyorlash uchun Samovar choynagi ham ochildi.",
          "The roses are already blooming! And look — the Teacup Kettle is now ready on your merge board!",
        ),
      ),
    ),

    // Chapter 1
    RestorationTask(
      id = "task_2_1",
      chapterIndex = 1,
      orderInChapter = 0,
      title = LocalizedText("Shisha gumbazni tiklash", "Mend the Glass Roof"),
      description = LocalizedText(
        "Issiqxonaning singan oynalarini yangilab quyosh nurini kiriting.",
        "Replace cracked panes so sunlight floods the conservatory.",
      ),
      starCost = 3,
      rewardCoins = 40,
      rewardEnergy = 15,
      dialogueSpeaker = LocalizedText("Usta Lukas", "Lukas the Carpenter"),
      dialogueEmoji = "🧑‍🔧",
      dialogueLines = listOf(
        LocalizedText(
          "Quyosh nurlari yana gumbazdan o'tmoqda. Endi issiqxonada gullar ikki barobar tez o'sadi!",
          "Sunlight is pouring through the dome again. The plants will thrive here now!",
        ),
      ),
    ),
    RestorationTask(
      id = "task_2_2",
      chapterIndex = 1,
      orderInChapter = 1,
      title = LocalizedText("Choy burchagini tuzish", "Set the Tea Corner"),
      description = LocalizedText(
        "Issiqxona ichiga stol qo'yib, mehmonlar uchun choy burchagi yasang.",
        "Arrange a cozy wrought-iron table for afternoon tea.",
      ),
      starCost = 3,
      rewardCoins = 50,
      rewardEnergy = 15,
      dialogueSpeaker = LocalizedText("Buvijon Klara", "Grandma Clara"),
      dialogueEmoji = "👵",
      dialogueLines = listOf(
        LocalizedText(
          "Yalpizli choy hidi bolalik xotiralarimni uyg'otdi. Bu yerda har doim musiqa yangrardi.",
          "The scent of mint tea brings back so many memories. There used to be music here every dusk.",
        ),
      ),
    ),
    RestorationTask(
      id = "task_2_3",
      chapterIndex = 1,
      orderInChapter = 2,
      title = LocalizedText("Noyob gullarni joylash", "Arrange Rare Blooms"),
      description = LocalizedText(
        "Bog'ning eng noyob guldastalarini issiqxona markaziga qo'ying.",
        "Display the manor's prized bouquets at the center pedestal.",
      ),
      starCost = 4,
      rewardCoins = 65,
      rewardEnergy = 20,
      dialogueSpeaker = LocalizedText("Botanik Mira", "Mira the Botanist"),
      dialogueEmoji = "👩‍🌾",
      dialogueLines = listOf(
        LocalizedText(
          "Ajoyib! Gullar tagidan qadimiy kutubxona kaliti chiqdi — 3-bob ochildi!",
          "Incredible! Hidden beneath the pedestal was the key to the Clockwork Study!",
        ),
      ),
    ),

    // Chapter 2
    RestorationTask(
      id = "task_3_1",
      chapterIndex = 2,
      orderInChapter = 0,
      title = LocalizedText("Chizmalarni tartiblash", "Sort the Blueprints"),
      description = LocalizedText(
        "Ish stolidagi eski me'mor chizmalarini tozalab tartibga keltiring.",
        "Dust off and organize the scattered architectural scrolls.",
      ),
      starCost = 4,
      rewardCoins = 60,
      rewardEnergy = 15,
      dialogueSpeaker = LocalizedText("Usta Lukas", "Lukas the Carpenter"),
      dialogueEmoji = "🧑‍🔧",
      dialogueLines = listOf(
        LocalizedText(
          "Bu chizmalarda ayvon ustidagi yashirin yulduzli mexanizm tasvirlangan ekan!",
          "These blueprints reveal a hidden clockwork mechanism leading to the upper terrace!",
        ),
      ),
    ),
    RestorationTask(
      id = "task_3_2",
      chapterIndex = 2,
      orderInChapter = 1,
      title = LocalizedText("Kaminni yoqish", "Light the Study Hearth"),
      description = LocalizedText(
        "Kutubxona kaminini tozalab, iliq olov yoqing.",
        "Sweep the stone fireplace and kindle a warm evening fire.",
      ),
      starCost = 5,
      rewardCoins = 75,
      rewardEnergy = 20,
      dialogueSpeaker = LocalizedText("Buvijon Klara", "Grandma Clara"),
      dialogueEmoji = "👵",
      dialogueLines = listOf(
        LocalizedText(
          "Xona isib ketdi. Qarang, kamin ustidagi soat strelkalari qimirlashga tayyor!",
          "The study feels alive again. Look — the grand clock above the mantle is ready to wind!",
        ),
      ),
    ),
    RestorationTask(
      id = "task_3_3",
      chapterIndex = 2,
      orderInChapter = 2,
      title = LocalizedText("Katta soatni burash", "Wind the Grand Clock"),
      description = LocalizedText(
        "Yulduzli soat mexanizmini ishga tushirib ayvon eshigini oching.",
        "Engage the Starlight Clock to unlock the Starlight Terrace.",
      ),
      starCost = 5,
      rewardCoins = 90,
      rewardEnergy = 25,
      dialogueSpeaker = LocalizedText("Buvijon Klara", "Grandma Clara"),
      dialogueEmoji = "👵",
      dialogueLines = listOf(
        LocalizedText(
          "Bong-bong! Soat ovozi bilan ayvon eshiklari ochildi. Oxirgi bob kutmoqda!",
          "Chime after chime, the terrace doors swing wide. Our final chapter awaits!",
        ),
      ),
    ),

    // Chapter 3
    RestorationTask(
      id = "task_4_1",
      chapterIndex = 3,
      orderInChapter = 0,
      title = LocalizedText("Yulduz chiroqlarini osish", "Hang Starlight Lanterns"),
      description = LocalizedText(
        "Ayvon bo'ylab porloq mis chiroqlarni ilib chiqing.",
        "String glowing copper lanterns across the terrace arches.",
      ),
      starCost = 6,
      rewardCoins = 90,
      rewardEnergy = 20,
      dialogueSpeaker = LocalizedText("Usta Lukas", "Lukas the Carpenter"),
      dialogueEmoji = "🧑‍🔧",
      dialogueLines = listOf(
        LocalizedText(
          "Tun osmoni ostida bu ayvon xuddi ertakdagidek ko'rinyapti!",
          "Under the night sky, the terrace looks straight out of a storybook!",
        ),
      ),
    ),
    RestorationTask(
      id = "task_4_2",
      chapterIndex = 3,
      orderInChapter = 1,
      title = LocalizedText("Ziyofat dasturxonini yozish", "Set the Royal Feast"),
      description = LocalizedText(
        "Barcha do'stlar uchun katta bayram dasturxonini bezang.",
        "Prepare the grand reunion banquet for everyone in the manor.",
      ),
      starCost = 6,
      rewardCoins = 110,
      rewardEnergy = 25,
      dialogueSpeaker = LocalizedText("Botanik Mira", "Mira the Botanist"),
      dialogueEmoji = "👩‍🌾",
      dialogueLines = listOf(
        LocalizedText(
          "Shunday mazali pishiriqlar va gullar bilan bu oqshom unutilmas bo'ladi!",
          "With pastries and blossoms like these, tonight will be unforgettable!",
        ),
      ),
    ),
    RestorationTask(
      id = "task_4_3",
      chapterIndex = 3,
      orderInChapter = 2,
      title = LocalizedText("Oltin chinorni uyg'otish", "Unveil the Golden Tree"),
      description = LocalizedText(
        "Saroy markazidagi afsonaviy Oltin chinorga jon bag'ishlang.",
        "Plant the legendary Golden Tree at the heart of the terrace.",
      ),
      starCost = 8,
      rewardCoins = 200,
      rewardEnergy = 50,
      dialogueSpeaker = LocalizedText("Buvijon Klara", "Grandma Clara"),
      dialogueEmoji = "👵",
      dialogueLines = listOf(
        LocalizedText(
          "Sen uddalading! Echoes Saroyi yana nurga to'ldi va bog' abadiy gullab-yashnaydi!",
          "You did it! Echoes Manor shines once more, and its garden will bloom forever!",
        ),
      ),
    ),
  )

  fun task(id: String): RestorationTask? = restorationTasks.find { it.id == id }

  val initialFixedOrders: List<StoryOrder> = listOf(
    StoryOrder(
      id = "ord_init_1",
      characterName = LocalizedText("Buvijon Klara", "Grandma Clara"),
      characterEmoji = "👵",
      quote = LocalizedText(
        "Darvoza yoniga ekish uchun novda kerak.",
        "I need a fresh sprout for the gate planter.",
      ),
      requiredItemIds = listOf("bot_2"),
      rewardCoins = 15,
      rewardStars = 1,
    ),
    StoryOrder(
      id = "ord_init_2",
      characterName = LocalizedText("Usta Lukas", "Lukas"),
      characterEmoji = "🧑‍🔧",
      quote = LocalizedText(
        "Zanglagan mixlarni olishga iskana berolasizmi?",
        "Could you craft an iron chisel for the gate?",
      ),
      requiredItemIds = listOf("work_2"),
      rewardCoins = 18,
      rewardStars = 1,
    ),
    StoryOrder(
      id = "ord_init_3",
      characterName = LocalizedText("Mira", "Mira"),
      characterEmoji = "👩‍🌾",
      quote = LocalizedText(
        "G'uncha va tosh — issiqxona namunasi uchun!",
        "A flower bud and a pebble for soil testing!",
      ),
      requiredItemIds = listOf("bot_3", "work_1"),
      rewardCoins = 26,
      rewardStars = 2,
    ),
  )

  private val characters = listOf(
    Triple(LocalizedText("Buvijon Klara", "Grandma Clara"), "👵", LocalizedText(
      "Saroyni bezashda yordamingiz juda zarur!",
      "Your help means everything for restoring the manor!",
    )),
    Triple(LocalizedText("Usta Lukas", "Lukas"), "🧑‍🔧", LocalizedText(
      "Bu buyumlar ta'mir ishini tezlashtiradi!",
      "These supplies will speed up the repairs!",
    )),
    Triple(LocalizedText("Botanik Mira", "Mira"), "👩‍🌾", LocalizedText(
      "Issiqxona uchun ayni kerakli narsa!",
      "Just what I needed for the conservatory!",
    )),
  )

  fun createOrder(orderNumber: Int, unlockedChains: Set<ItemChain>, completedTasks: Int): StoryOrder {
    val tierCap = when {
      completedTasks >= 8 -> 6
      completedTasks >= 4 -> 5
      completedTasks >= 2 -> 4
      else -> 3
    }
    val availableChains = unlockedChains.filter {
      it == ItemChain.BOTANY || it == ItemChain.WORKSHOP || it == ItemChain.KITCHEN
    }.ifEmpty { listOf(ItemChain.BOTANY) }

    val firstChain = availableChains[orderNumber % availableChains.size]
    val firstLevel = (2 + (orderNumber % (tierCap - 1).coerceAtLeast(1))).coerceIn(2, tierCap)
    val firstId = chainItemId(firstChain, firstLevel)

    val reqs = mutableListOf(firstId)
    if (orderNumber % 2 == 1 && availableChains.size > 1) {
      val secondChain = availableChains[(orderNumber + 1) % availableChains.size]
      val secondLevel = (1 + (orderNumber % 3)).coerceIn(1, (tierCap - 1).coerceAtLeast(2))
      reqs += chainItemId(secondChain, secondLevel)
    }

    val totalValue = reqs.sumOf { item(it).sellValue }
    val stars = (reqs.sumOf { item(it).level } / 2).coerceIn(1, 5)
    val charInfo = characters[orderNumber % characters.size]

    return StoryOrder(
      id = "ord_$orderNumber",
      characterName = charInfo.first,
      characterEmoji = charInfo.second,
      quote = charInfo.third,
      requiredItemIds = reqs,
      rewardCoins = (totalValue * 2 + 10).coerceAtLeast(15),
      rewardStars = stars,
    )
  }

  private fun chainItemId(chain: ItemChain, level: Int): String =
    when (chain) {
      ItemChain.BOTANY -> "bot_$level"
      ItemChain.WORKSHOP -> "work_$level"
      ItemChain.KITCHEN -> "kit_$level"
      else -> "bot_2"
    }

  fun initialBoard(): List<BoardTile> {
    val tiles = MutableList(GameState.BOARD_SIZE) { index -> BoardTile(index = index) }

    // Pre-placed unlocked generators
    tiles[19] = BoardTile(19, itemId = "gen_botany", cobwebbed = false)
    tiles[22] = BoardTile(22, itemId = "gen_workshop", cobwebbed = false)

    // Helpful starter items in center for immediate first merges!
    tiles[14] = BoardTile(14, itemId = "bot_1", cobwebbed = false)
    tiles[15] = BoardTile(15, itemId = "bot_1", cobwebbed = false)
    tiles[20] = BoardTile(20, itemId = "work_1", cobwebbed = false)
    tiles[21] = BoardTile(21, itemId = "work_1", cobwebbed = false)

    // Cobwebbed edge items to unlock by merging matching items onto them!
    tiles[0] = BoardTile(0, itemId = "coin_1", cobwebbed = true)
    tiles[5] = BoardTile(5, itemId = "star_1", cobwebbed = true)
    tiles[7] = BoardTile(7, itemId = "bot_2", cobwebbed = true)
    tiles[10] = BoardTile(10, itemId = "work_2", cobwebbed = true)
    tiles[26] = BoardTile(26, itemId = "energy_1", cobwebbed = true)
    tiles[27] = BoardTile(27, itemId = "bot_3", cobwebbed = true)
    tiles[36] = BoardTile(36, itemId = "coin_1", cobwebbed = true)
    tiles[41] = BoardTile(41, itemId = "star_1", cobwebbed = true)

    return tiles
  }

  fun initialState(nowMs: Long = System.currentTimeMillis()): GameState {
    val board = initialBoard()
    val discovered = board.mapNotNull { it.itemId }.toMutableSet()
    return GameState(
      tiles = board,
      energy = 50,
      maxEnergy = 50,
      lastEnergyTickMs = nowMs,
      coins = 40,
      stars = 1,
      xp = 0,
      playerLevel = 1,
      activeOrders = initialFixedOrders,
      completedOrderCount = 0,
      completedTaskIds = emptySet(),
      discoveredItemIds = discovered,
      lastBanner = LocalizedText(
        "Boshlash uchun ikkita bir xil buyumni ustma-ust sudrang!",
        "Drag two matching items together to merge!",
      ),
    )
  }
}
