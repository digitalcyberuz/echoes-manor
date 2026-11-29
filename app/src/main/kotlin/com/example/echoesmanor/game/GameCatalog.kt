package com.example.echoesmanor.game

object GameCatalog {
  val items: List<ItemDef> = listOf(
    // Generators (Lv1 & Lv2 — two Lv1s can merge into Lv2!)
    ItemDef(
      id = "gen_coffee_1",
      chain = ItemChain.GENERATOR,
      level = 1,
      maxLevel = 2,
      name = LocalizedText("Kofe mashinasi", "Espresso Maker"),
      description = LocalizedText(
        "2 marta bosing: qahva va shirinliklar chiqaradi (1 ⚡).",
        "Double-tap to brew coffee & pastries (1 ⚡).",
      ),
      sellValue = 0,
      spawnsChain = ItemChain.COFFEE,
      nextItemId = "gen_coffee_2",
    ),
    ItemDef(
      id = "gen_coffee_2",
      chain = ItemChain.GENERATOR,
      level = 2,
      maxLevel = 2,
      name = LocalizedText("Oltin Barista bari", "Golden Barista Bar"),
      description = LocalizedText(
        "Kuchli generator: yuqori darajali taomlar tezroq chiqadi!",
        "Upgraded brewer: higher chance of Lv2-Lv3 drops!",
      ),
      sellValue = 0,
      spawnsChain = ItemChain.COFFEE,
    ),
    ItemDef(
      id = "gen_seafood_1",
      chain = ItemChain.GENERATOR,
      level = 1,
      maxLevel = 2,
      name = LocalizedText("Baliqchi savati", "Harbor Cooler"),
      description = LocalizedText(
        "2 marta bosing: dengiz taomlari chiqaradi (1 ⚡).",
        "Double-tap to catch fresh seafood (1 ⚡).",
      ),
      sellValue = 0,
      spawnsChain = ItemChain.SEAFOOD,
      nextItemId = "gen_seafood_2",
    ),
    ItemDef(
      id = "gen_seafood_2",
      chain = ItemChain.GENERATOR,
      level = 2,
      maxLevel = 2,
      name = LocalizedText("Kapitan muzlatkichi", "Captain's Icebox"),
      description = LocalizedText(
        "Kuchli dengiz generatori: tez-tez baliq va sushi chiqadi!",
        "Upgraded cooler: frequent Lv2-Lv3 seafood drops!",
      ),
      sellValue = 0,
      spawnsChain = ItemChain.SEAFOOD,
    ),
    ItemDef(
      id = "gen_decor_1",
      chain = ItemChain.GENERATOR,
      level = 1,
      maxLevel = 2,
      name = LocalizedText("Sohil ustaxonasi", "Craft Basket"),
      description = LocalizedText(
        "2 marta bosing: kafe bezaklari chiqaradi (1 ⚡).",
        "Double-tap to craft coastal decor (1 ⚡).",
      ),
      sellValue = 0,
      spawnsChain = ItemChain.DECOR,
      nextItemId = "gen_decor_2",
    ),
    ItemDef(
      id = "gen_decor_2",
      chain = ItemChain.GENERATOR,
      level = 2,
      maxLevel = 2,
      name = LocalizedText("Me'mor sandig'i", "Artisan Chest"),
      description = LocalizedText(
        "Kuchli bezak generatori!",
        "Upgraded artisan chest!",
      ),
      sellValue = 0,
      spawnsChain = ItemChain.DECOR,
    ),

    // Coffee & Bakery Chain (1..7)
    ItemDef(
      id = "cof_1",
      chain = ItemChain.COFFEE,
      level = 1,
      maxLevel = 7,
      name = LocalizedText("Qahva doni", "Coffee Beans"),
      description = LocalizedText("Birlashtiring: issiq espresso.", "Merge two to brew an espresso."),
      sellValue = 2,
      nextItemId = "cof_2",
    ),
    ItemDef(
      id = "cof_2",
      chain = ItemChain.COFFEE,
      level = 2,
      maxLevel = 7,
      name = LocalizedText("Espresso", "Espresso Shot"),
      description = LocalizedText("Birlashtiring: ko'pikli latte.", "Merge two to pour a creamy latte."),
      sellValue = 4,
      nextItemId = "cof_3",
    ),
    ItemDef(
      id = "cof_3",
      chain = ItemChain.COFFEE,
      level = 3,
      maxLevel = 7,
      name = LocalizedText("Karamel Latte", "Caramel Latte"),
      description = LocalizedText("Birlashtiring: issiq kruassan.", "Merge two to bake a butter croissant."),
      sellValue = 8,
      nextItemId = "cof_4",
      bubbleGemCost = 5,
    ),
    ItemDef(
      id = "cof_4",
      chain = ItemChain.COFFEE,
      level = 4,
      maxLevel = 7,
      name = LocalizedText("Oltin Kruassan", "Butter Croissant"),
      description = LocalizedText("Birlashtiring: qulupnayli tort.", "Merge two for a glazed berry cake."),
      sellValue = 16,
      nextItemId = "cof_5",
      bubbleGemCost = 8,
    ),
    ItemDef(
      id = "cof_5",
      chain = ItemChain.COFFEE,
      level = 5,
      maxLevel = 7,
      name = LocalizedText("Rezavorli Tort", "Berry Cake"),
      description = LocalizedText("Birlashtiring: uch qavatli desert.", "Merge two for a pastry tower."),
      sellValue = 32,
      nextItemId = "cof_6",
      bubbleGemCost = 14,
    ),
    ItemDef(
      id = "cof_6",
      chain = ItemChain.COFFEE,
      level = 6,
      maxLevel = 7,
      name = LocalizedText("Shirinlik minorasi", "Pastry Tower"),
      description = LocalizedText("Birlashtiring: Grand Bistro to'plami!", "Merge two for the Grand Cafe Feast!"),
      sellValue = 64,
      nextItemId = "cof_7",
      bubbleGemCost = 22,
    ),
    ItemDef(
      id = "cof_7",
      chain = ItemChain.COFFEE,
      level = 7,
      maxLevel = 7,
      name = LocalizedText("Grand Bistro Seti", "Grand Cafe Set"),
      description = LocalizedText("Oshpaz Linaning maxsus firma taomi!", "Lina's signature harbor masterwork!"),
      sellValue = 128,
    ),

    // Seafood & Grill Chain (1..7)
    ItemDef(
      id = "sea_1",
      chain = ItemChain.SEAFOOD,
      level = 1,
      maxLevel = 7,
      name = LocalizedText("Krevetka", "Fresh Shrimp"),
      description = LocalizedText("Birlashtiring: qovurilgan baliq.", "Merge two to grill harbor fish."),
      sellValue = 2,
      nextItemId = "sea_2",
    ),
    ItemDef(
      id = "sea_2",
      chain = ItemChain.SEAFOOD,
      level = 2,
      maxLevel = 7,
      name = LocalizedText("Gril baliq", "Grilled Fish"),
      description = LocalizedText("Birlashtiring: dengiz pastasi.", "Merge two for seaside clam pasta."),
      sellValue = 4,
      nextItemId = "sea_3",
    ),
    ItemDef(
      id = "sea_3",
      chain = ItemChain.SEAFOOD,
      level = 3,
      maxLevel = 7,
      name = LocalizedText("Dengiz pastasi", "Clam Pasta"),
      description = LocalizedText("Birlashtiring: lososli poke.", "Merge two for a salmon bowl."),
      sellValue = 8,
      nextItemId = "sea_4",
      bubbleGemCost = 5,
    ),
    ItemDef(
      id = "sea_4",
      chain = ItemChain.SEAFOOD,
      level = 4,
      maxLevel = 7,
      name = LocalizedText("Lososli Boul", "Salmon Bowl"),
      description = LocalizedText("Birlashtiring: sushi qayiqchasi.", "Merge two for an artisan sushi boat."),
      sellValue = 16,
      nextItemId = "sea_5",
      bubbleGemCost = 8,
    ),
    ItemDef(
      id = "sea_5",
      chain = ItemChain.SEAFOOD,
      level = 5,
      maxLevel = 7,
      name = LocalizedText("Sushi Qayig'i", "Sushi Boat"),
      description = LocalizedText("Birlashtiring: shohona omar.", "Merge two for a golden lobster platter."),
      sellValue = 32,
      nextItemId = "sea_6",
      bubbleGemCost = 14,
    ),
    ItemDef(
      id = "sea_6",
      chain = ItemChain.SEAFOOD,
      level = 6,
      maxLevel = 7,
      name = LocalizedText("Omar Taomi", "Lobster Platter"),
      description = LocalizedText("Birlashtiring: Kapitan ziyofati!", "Merge two for the Captain's Feast!"),
      sellValue = 64,
      nextItemId = "sea_7",
      bubbleGemCost = 22,
    ),
    ItemDef(
      id = "sea_7",
      chain = ItemChain.SEAFOOD,
      level = 7,
      maxLevel = 7,
      name = LocalizedText("Kapitan Ziyofati", "Captain's Feast"),
      description = LocalizedText("Sohil restoranining eng mashhur taomi.", "The finest seafood spread on the coast."),
      sellValue = 128,
    ),

    // Coastal Decor & Craft Chain (1..6)
    ItemDef(
      id = "dec_1",
      chain = ItemChain.DECOR,
      level = 1,
      maxLevel = 6,
      name = LocalizedText("Sadaf chig'anoq", "Seashell"),
      description = LocalizedText("Birlashtiring: dengiz shishasi.", "Merge two into polished sea glass."),
      sellValue = 2,
      nextItemId = "dec_2",
    ),
    ItemDef(
      id = "dec_2",
      chain = ItemChain.DECOR,
      level = 2,
      maxLevel = 6,
      name = LocalizedText("Dengiz shishasi", "Sea Glass"),
      description = LocalizedText("Birlashtiring: xushbo'y sham.", "Merge two to pour an amber candle."),
      sellValue = 4,
      nextItemId = "dec_3",
    ),
    ItemDef(
      id = "dec_3",
      chain = ItemChain.DECOR,
      level = 3,
      maxLevel = 6,
      name = LocalizedText("Qahrabo sham", "Amber Candle"),
      description = LocalizedText("Birlashtiring: guldor vaza.", "Merge two to arrange a coastal vase."),
      sellValue = 9,
      nextItemId = "dec_4",
      bubbleGemCost = 6,
    ),
    ItemDef(
      id = "dec_4",
      chain = ItemChain.DECOR,
      level = 4,
      maxLevel = 6,
      name = LocalizedText("Sopol vaza", "Coastal Vase"),
      description = LocalizedText("Birlashtiring: mis chiroq.", "Merge two to forge a harbor lantern."),
      sellValue = 18,
      nextItemId = "dec_5",
      bubbleGemCost = 10,
    ),
    ItemDef(
      id = "dec_5",
      chain = ItemChain.DECOR,
      level = 5,
      maxLevel = 6,
      name = LocalizedText("Mis fonus", "Harbor Lantern"),
      description = LocalizedText("Birlashtiring: Sohil favvorasi!", "Merge two for the Starlight Fountain!"),
      sellValue = 36,
      nextItemId = "dec_6",
      bubbleGemCost = 16,
    ),
    ItemDef(
      id = "dec_6",
      chain = ItemChain.DECOR,
      level = 6,
      maxLevel = 6,
      name = LocalizedText("Sohil Favvorasi", "Harbor Fountain"),
      description = LocalizedText("Kafe hovlisiga fayz bag'ishlaydi.", "A gleaming centerpiece for the patio."),
      sellValue = 72,
    ),

    // Rewards
    ItemDef(
      id = "coin_1",
      chain = ItemChain.REWARD,
      level = 1,
      maxLevel = 4,
      name = LocalizedText("Mis tanga", "Bronze Coin"),
      description = LocalizedText("2x bosing: +4 🪙 yoki birlashtiring.", "Double-tap (+4 🪙) or merge up."),
      sellValue = 4,
      rewardKind = RewardKind.COINS,
      rewardAmount = 4,
      nextItemId = "coin_2",
    ),
    ItemDef(
      id = "coin_2",
      chain = ItemChain.REWARD,
      level = 2,
      maxLevel = 4,
      name = LocalizedText("Kumush tangalar", "Silver Stack"),
      description = LocalizedText("2x bosing: +12 🪙 yoki birlashtiring.", "Double-tap (+12 🪙) or merge up."),
      sellValue = 12,
      rewardKind = RewardKind.COINS,
      rewardAmount = 12,
      nextItemId = "coin_3",
    ),
    ItemDef(
      id = "coin_3",
      chain = ItemChain.REWARD,
      level = 3,
      maxLevel = 4,
      name = LocalizedText("Oltin xalta", "Gold Pouch"),
      description = LocalizedText("2x bosing: +30 🪙 yoki birlashtiring.", "Double-tap (+30 🪙) or merge up."),
      sellValue = 30,
      rewardKind = RewardKind.COINS,
      rewardAmount = 30,
      nextItemId = "coin_4",
    ),
    ItemDef(
      id = "coin_4",
      chain = ItemChain.REWARD,
      level = 4,
      maxLevel = 4,
      name = LocalizedText("Xazina sandig'i", "Treasure Chest"),
      description = LocalizedText("2x bosing: +75 🪙!", "Double-tap to claim +75 🪙!"),
      sellValue = 75,
      rewardKind = RewardKind.COINS,
      rewardAmount = 75,
    ),
    ItemDef(
      id = "energy_1",
      chain = ItemChain.REWARD,
      level = 1,
      maxLevel = 3,
      name = LocalizedText("Quvvat uchquni", "Energy Spark"),
      description = LocalizedText("2x bosing: +6 ⚡ yoki birlashtiring.", "Double-tap (+6 ⚡) or merge up."),
      sellValue = 3,
      rewardKind = RewardKind.ENERGY,
      rewardAmount = 6,
      nextItemId = "energy_2",
    ),
    ItemDef(
      id = "energy_2",
      chain = ItemChain.REWARD,
      level = 2,
      maxLevel = 3,
      name = LocalizedText("Quvvat shari", "Energy Orb"),
      description = LocalizedText("2x bosing: +16 ⚡ yoki birlashtiring.", "Double-tap (+16 ⚡) or merge up."),
      sellValue = 8,
      rewardKind = RewardKind.ENERGY,
      rewardAmount = 16,
      nextItemId = "energy_3",
    ),
    ItemDef(
      id = "energy_3",
      chain = ItemChain.REWARD,
      level = 3,
      maxLevel = 3,
      name = LocalizedText("Chaqmoq shishasi", "Lightning Flask"),
      description = LocalizedText("2x bosing: +40 ⚡!", "Double-tap to restore +40 ⚡!"),
      sellValue = 18,
      rewardKind = RewardKind.ENERGY,
      rewardAmount = 40,
    ),
    ItemDef(
      id = "gem_1",
      chain = ItemChain.REWARD,
      level = 1,
      maxLevel = 3,
      name = LocalizedText("Olmos parchasi", "Gem Shard"),
      description = LocalizedText("2x bosing: +2 💎 yoki birlashtiring.", "Double-tap (+2 💎) or merge up."),
      sellValue = 5,
      rewardKind = RewardKind.GEMS,
      rewardAmount = 2,
      nextItemId = "gem_2",
    ),
    ItemDef(
      id = "gem_2",
      chain = ItemChain.REWARD,
      level = 2,
      maxLevel = 3,
      name = LocalizedText("Moviy olmos", "Sapphire Gem"),
      description = LocalizedText("2x bosing: +6 💎 yoki birlashtiring.", "Double-tap (+6 💎) or merge up."),
      sellValue = 12,
      rewardKind = RewardKind.GEMS,
      rewardAmount = 6,
      nextItemId = "gem_3",
    ),
    ItemDef(
      id = "gem_3",
      chain = ItemChain.REWARD,
      level = 3,
      maxLevel = 3,
      name = LocalizedText("Olmos toji", "Royal Diamond"),
      description = LocalizedText("2x bosing: +15 💎!", "Double-tap to claim +15 💎!"),
      sellValue = 25,
      rewardKind = RewardKind.GEMS,
      rewardAmount = 15,
    ),
    ItemDef(
      id = "star_1",
      chain = ItemChain.REWARD,
      level = 1,
      maxLevel = 2,
      name = LocalizedText("Yulduz kaliti", "Star Key"),
      description = LocalizedText("2x bosing: +1 ⭐ yoki birlashtiring.", "Double-tap (+1 ⭐) or merge up."),
      sellValue = 6,
      rewardKind = RewardKind.STARS,
      rewardAmount = 1,
      nextItemId = "star_2",
    ),
    ItemDef(
      id = "star_2",
      chain = ItemChain.REWARD,
      level = 2,
      maxLevel = 2,
      name = LocalizedText("Oltin yulduz", "Golden Star"),
      description = LocalizedText("2x bosing: +3 ⭐!", "Double-tap to claim +3 ⭐!"),
      sellValue = 18,
      rewardKind = RewardKind.STARS,
      rewardAmount = 3,
    ),
  )

  private val itemsById: Map<String, ItemDef> = items.associateBy { it.id }

  fun item(id: String): ItemDef = itemsById[id] ?: error("Unknown item id: $id")

  fun findItemOrNull(id: String?): ItemDef? = id?.let(itemsById::get)

  val chapters: List<StoryChapter> = listOf(
    StoryChapter(
      index = 0,
      title = LocalizedText("1-bob: Kuygan Pirs va Qaytish", "Chapter 1: Ashes on the Pier"),
      subtitle = LocalizedText(
        "Sirli yong'indan keyin kafeni tozalang",
        "Clear the burnt deck and investigate the sabotage",
      ),
      accentColorHex = 0xFFD97B38,
    ),
    StoryChapter(
      index = 1,
      title = LocalizedText("2-bob: Dengiz Ayvoni", "Chapter 2: The Harbor Patio"),
      subtitle = LocalizedText(
        "Ayvonni bezang va guvohni toping",
        "Style the seaside terrace and question Chef Marco",
      ),
      accentColorHex = 0xFF2B8C82,
    ),
    StoryChapter(
      index = 2,
      title = LocalizedText("3-bob: Yashirin Retsept Seyfi", "Chapter 3: The Secret Recipe Vault"),
      subtitle = LocalizedText(
        "Qulf ortidagi sirli xatni oching",
        "Unlock the hidden cellar and uncover the culprit",
      ),
      accentColorHex = 0xFF4C6FB5,
    ),
    StoryChapter(
      index = 3,
      title = LocalizedText("4-bob: Katta Ochilish Kechasi", "Chapter 4: Grand Reopening"),
      subtitle = LocalizedText(
        "Echoes Harbor kafesini shahar yulduziga aylantiring",
        "Turn Echoes Harbor into the coast's brightest bistro",
      ),
      accentColorHex = 0xFF9C4B86,
    ),
  )

  val restorationTasks: List<RestorationTask> = listOf(
    // Chapter 0
    RestorationTask(
      id = "task_1_1",
      chapterIndex = 0,
      orderInChapter = 0,
      title = LocalizedText("Kuygan ayvonni tozalash", "Sweep the Burnt Deck"),
      description = LocalizedText(
        "Eshik oldidagi kul va singan taxtalarni olib tashlang.",
        "Clear the charred planks outside the bistro entrance.",
      ),
      starCost = 1,
      rewardCoins = 25,
      rewardEnergy = 15,
      styleOptions = listOf(
        StyleOption(0, LocalizedText("Qarag'ay taxta", "Warm Pine"), 0xFFB88454, 0xFF8C5D34),
        StyleOption(1, LocalizedText("Oq tosh", "Coastal Stone"), 0xFFDCD6CB, 0xFFA69E92),
        StyleOption(2, LocalizedText("Moviy mozaika", "Harbor Slate"), 0xFF7D9BB0, 0xFF4F6C82),
      ),
      dialogueLines = listOf(
        DialogueLine(
          "lina",
          LocalizedText("Lina", "Lina"),
          LocalizedText(
            "Xolam menga qoldirgan kafe... Kimdir ochilishdan bir kun oldin ataylab o't qo'yganga o'xshaydi!",
            "Aunt Evelyn's bistro... This wasn't an accident. Someone sabotaged it right before opening day!",
          ),
        ),
        DialogueLine(
          "sam",
          LocalizedText("Usta Sem", "Sam"),
          LocalizedText(
            "Qara, Lina — eshik yonidan qimmatbaho oltin zajigalka topdim. Birgalikda hammasini tiklaymiz va sirni ochamiz!",
            "Look, Lina — I found a monogrammed lighter near the door. Let's rebuild and trace who dropped it!",
          ),
        ),
      ),
    ),
    RestorationTask(
      id = "task_1_2",
      chapterIndex = 0,
      orderInChapter = 1,
      title = LocalizedText("Soyabonli ayvon o'rnatish", "Raise Bistro Awning"),
      description = LocalizedText(
        "Kafe peshtoqiga yangi chiziqli soyabon o'rnating.",
        "Install a fresh striped awning above the front windows.",
      ),
      starCost = 2,
      rewardCoins = 35,
      rewardEnergy = 15,
      styleOptions = listOf(
        StyleOption(0, LocalizedText("Qizil-oq klassika", "Coral Stripe"), 0xFFD95B43, 0xFFFFF7EE),
        StyleOption(1, LocalizedText("Dengiz ko'ki", "Riviera Blue"), 0xFF2B7A9B, 0xFFF2FAFF),
        StyleOption(2, LocalizedText("Zumrad yashil", "Sage Bistro"), 0xFF3A7D56, 0xFFF4FBF6),
      ),
      dialogueLines = listOf(
        DialogueLine(
          "clara",
          LocalizedText("Muxbir Klara", "Inspector Clara"),
          LocalizedText(
            "Yangi soyabon uzoqdan ko'rinib turibdi! Aytgancha, kecha tunda raqib oshpaz Marko shu atrofda yurganini ko'rishgan...",
            "That awning already turns heads! Word is Chef Marco from across the pier was spotted here last night...",
          ),
        ),
      ),
    ),
    RestorationTask(
      id = "task_1_3",
      chapterIndex = 0,
      orderInChapter = 2,
      title = LocalizedText("Kafe peshtaxtasini ochish", "Open Decor Workshop"),
      description = LocalizedText(
        "Mehmonlar uchun peshtaxtani bezab, Sohil ustaxonasini oching.",
        "Restore the counter display and unlock the Craft Basket generator!",
      ),
      starCost = 2,
      rewardCoins = 50,
      rewardEnergy = 20,
      rewardGems = 5,
      unlockItemId = "gen_decor_1",
      dialogueLines = listOf(
        DialogueLine(
          "lina",
          LocalizedText("Lina", "Lina"),
          LocalizedText(
            "Ana endi Sohil ustaxonasi savati ham doskamizda! Bezaklar yasab kafeni yanada chiroyli qilamiz.",
            "Awesome — the Craft Basket is now on our board! Time to craft coastal decor for the patio.",
          ),
        ),
      ),
    ),

    // Chapter 1
    RestorationTask(
      id = "task_2_1",
      chapterIndex = 1,
      orderInChapter = 0,
      title = LocalizedText("Sohil stolchalarini qo'yish", "Set Patio Tables"),
      description = LocalizedText(
        "Dengiz bo'yiga soyabonli kafe stollarini joylashtiring.",
        "Arrange sunlit cafe tables and umbrellas overlooking the water.",
      ),
      starCost = 3,
      rewardCoins = 55,
      rewardEnergy = 18,
      styleOptions = listOf(
        StyleOption(0, LocalizedText("Oltin quyosh", "Sunburst Gold"), 0xFFE8A838, 0xFFFFF5DC),
        StyleOption(1, LocalizedText("Lavanda bog'i", "Lavender Mist"), 0xFF8E6BB8, 0xFFF7F0FF),
        StyleOption(2, LocalizedText("Marjon pushti", "Sunset Coral"), 0xFFE06D6D, 0xFFFFF0F0),
      ),
      dialogueLines = listOf(
        DialogueLine(
          "marco",
          LocalizedText("Oshpaz Marko", "Chef Marco"),
          LocalizedText(
            "Men yong'in chiqarmadim, Lina! Aksincha, sening xolang menga ham ustozlik qilgan. Zajigalka mening emas — shahar meriniki!",
            "I didn't set that fire, Lina! Your aunt mentored me too. That gold lighter belongs to the Harbor Developer!",
          ),
        ),
      ),
    ),
    RestorationTask(
      id = "task_2_2",
      chapterIndex = 1,
      orderInChapter = 1,
      title = LocalizedText("Gul tuvaklarini bezash", "Plant Harbor Blooms"),
      description = LocalizedText(
        "Kafe devorlari bo'ylab rang-barang gulzorlar eking.",
        "Fill the window boxes and terrace borders with blooming flowers.",
      ),
      starCost = 3,
      rewardCoins = 65,
      rewardEnergy = 20,
      styleOptions = listOf(
        StyleOption(0, LocalizedText("Atirgul bog'i", "Crimson Roses"), 0xFFD93F63, 0xFF478A52),
        StyleOption(1, LocalizedText("Kungaboqar", "Sunny Marigold"), 0xFFF2B229, 0xFF4A8C4F),
        StyleOption(2, LocalizedText("Moviy gortenziya", "Sea Hydrangea"), 0xFF4B91D6, 0xFF3E7D60),
      ),
      dialogueLines = listOf(
        DialogueLine(
          "lina",
          LocalizedText("Lina", "Lina"),
          LocalizedText(
            "Demak, developer yerimizni arzon sotib olish uchun kafeni yopmoqchi bo'lgan! Unga qarshi dalil topishimiz kerak.",
            "So the developer tried to drive us out to buy the pier cheap! We need proof from Aunt Evelyn's vault.",
          ),
        ),
      ),
    ),
    RestorationTask(
      id = "task_2_3",
      chapterIndex = 1,
      orderInChapter = 2,
      title = LocalizedText("Ikkinchi Kofe mashinasi", "Upgrade Espresso Station"),
      description = LocalizedText(
        "Marko hadya qilgan ikkinchi kofe mashinasini oling (birlashtiring!).",
        "Accept Chef Marco's spare Espresso Maker — merge two to reach Lv.2!",
      ),
      starCost = 4,
      rewardCoins = 80,
      rewardEnergy = 25,
      rewardGems = 6,
      unlockItemId = "gen_coffee_1",
      dialogueLines = listOf(
        DialogueLine(
          "marco",
          LocalizedText("Oshpaz Marko", "Chef Marco"),
          LocalizedText(
            "Mana mening zaxira kofe mashinam! Ikkita 1-darajali mashinani birlashtirsang, Oltin Barista bariga aylanadi.",
            "Take my spare Espresso Maker! Merge two Lv.1 makers on your board to unlock the Golden Barista Bar!",
          ),
        ),
      ),
    ),

    // Chapter 2
    RestorationTask(
      id = "task_3_1",
      chapterIndex = 2,
      orderInChapter = 0,
      title = LocalizedText("Yashirin yerto'lani ochish", "Unlock the Cellar Vault"),
      description = LocalizedText(
        "Pol ostidagi eski temir eshik qulfini oching.",
        "Pry open the hidden cellar trapdoor beneath the kitchen.",
      ),
      starCost = 4,
      rewardCoins = 85,
      rewardEnergy = 20,
      dialogueLines = listOf(
        DialogueLine(
          "sam",
          LocalizedText("Usta Sem", "Sam"),
          LocalizedText(
            "Ichkarida xolangning asl vasiyatnomasi va developer bilan tuzilgan soxta shartnoma nusxasi turibdi!",
            "Look inside! Your aunt's true deed AND the developer's forged buyout papers are right here!",
          ),
        ),
      ),
    ),
    RestorationTask(
      id = "task_3_2",
      chapterIndex = 2,
      orderInChapter = 1,
      title = LocalizedText("Kecha chiroqlarini osish", "String Bistro Fairy Lights"),
      description = LocalizedText(
        "Ayvon bo'ylab iliq yaltiroq chiroqlarni yoqing.",
        "Hang warm glowing string lights across the pier pergola.",
      ),
      starCost = 5,
      rewardCoins = 100,
      rewardEnergy = 25,
      styleOptions = listOf(
        StyleOption(0, LocalizedText("Iliq asal nuri", "Warm Amber"), 0xFFFFD15C, 0xFFFFF4C2),
        StyleOption(1, LocalizedText("Moviy yulduzlar", "Starlight Cyan"), 0xFF6BE5FF, 0xFFE3FBFF),
        StyleOption(2, LocalizedText("Pushti oqshom", "Rose Lanterns"), 0xFFFF88B5, 0xFFFFE5F0),
      ),
      dialogueLines = listOf(
        DialogueLine(
          "clara",
          LocalizedText("Muxbir Klara", "Inspector Clara"),
          LocalizedText(
            "Hujjatlarni gazeta uchun suratga oldim! Ertaga butun shahar haqiqatni bilib oladi.",
            "I photographed the papers for the front page! Tomorrow the whole harbor knows the truth.",
          ),
        ),
      ),
    ),
    RestorationTask(
      id = "task_3_3",
      chapterIndex = 2,
      orderInChapter = 2,
      title = LocalizedText("Ikkinchi Baliqchi savati", "Captain's Cooler Gift"),
      description = LocalizedText(
        "Dengizchilar yordami sifatida ikkinchi baliq savatini qo'shing.",
        "Receive a second Harbor Cooler — merge two for the Captain's Icebox!",
      ),
      starCost = 5,
      rewardCoins = 110,
      rewardEnergy = 25,
      rewardGems = 8,
      unlockItemId = "gen_seafood_1",
      dialogueLines = listOf(
        DialogueLine(
          "lina",
          LocalizedText("Lina", "Lina"),
          LocalizedText(
            "Yana bir Baliqchi savati! Endi dengiz taomlari ikki barobar tez tayyor bo'ladi.",
            "A second Harbor Cooler! Now we can merge them into the Captain's Icebox!",
          ),
        ),
      ),
    ),

    // Chapter 3
    RestorationTask(
      id = "task_4_1",
      chapterIndex = 3,
      orderInChapter = 0,
      title = LocalizedText("Sohil favvorasini o'rnatish", "Build Harbor Fountain"),
      description = LocalizedText(
        "Kafe hovlisi markazida marmar favvorani ishga tushiring.",
        "Erect a gleaming marble fountain at the center of the plaza.",
      ),
      starCost = 6,
      rewardCoins = 120,
      rewardEnergy = 25,
      styleOptions = listOf(
        StyleOption(0, LocalizedText("Oq marmar", "Ivory Marble"), 0xFFF3EFE6, 0xFF63C5E8),
        StyleOption(1, LocalizedText("Oltin bronza", "Gilded Bronze"), 0xFFD9A441, 0xFF56B7D9),
        StyleOption(2, LocalizedText("Firuzarang tosh", "Turquoise Tile"), 0xFF3AA6A6, 0xFF9BE7F5),
      ),
      dialogueLines = listOf(
        DialogueLine(
          "sam",
          LocalizedText("Usta Sem", "Sam"),
          LocalizedText(
            "Suv jildirashi dengiz shovqini bilan uyg'unlashdi. Kafe haqiqiy marvaridga aylandi!",
            "The fountain sparkles right beside the waves. Echoes Harbor is a true coastal gem!",
          ),
        ),
      ),
    ),
    RestorationTask(
      id = "task_4_2",
      chapterIndex = 3,
      orderInChapter = 1,
      title = LocalizedText("Neon BISTRO belgisini yoqish", "Light the Rooftop Sign"),
      description = LocalizedText(
        "Tom ustidagi katta BISTRO yozuvini yoriting.",
        "Mount and illuminate the iconic ECHOES HARBOR rooftop sign.",
      ),
      starCost = 6,
      rewardCoins = 140,
      rewardEnergy = 30,
      styleOptions = listOf(
        StyleOption(0, LocalizedText("Oltin yog'och", "Classic Gold"), 0xFFFFC847, 0xFF4A2E19),
        StyleOption(1, LocalizedText("Neon pushti", "Harbor Neon"), 0xFFFF5C93, 0xFF281D38),
        StyleOption(2, LocalizedText("Dengiz nuri", "Ocean Glow"), 0xFF3CD6C8, 0xFF1A313D),
      ),
      dialogueLines = listOf(
        DialogueLine(
          "marco",
          LocalizedText("Oshpaz Marko", "Chef Marco"),
          LocalizedText(
            "Bu yorug'lik dengizdagi kemalardan ham ko'rinib turibdi! Barcha mehmonlar shu yerga oshiqmoqda.",
            "Ships out at sea can spot that glow! Guests are lining up along the pier!",
          ),
        ),
      ),
    ),
    RestorationTask(
      id = "task_4_3",
      chapterIndex = 3,
      orderInChapter = 2,
      title = LocalizedText("Katta Ochilish Ziyofati", "Host the Grand Reopening"),
      description = LocalizedText(
        "Butun shaharni yig'ib Echoes Harbor kafesini tantanali oching!",
        "Celebrate with the whole harbor as Echoes Harbor Bistro reopens in glory!",
      ),
      starCost = 8,
      rewardCoins = 250,
      rewardEnergy = 60,
      rewardGems = 20,
      dialogueLines = listOf(
        DialogueLine(
          "lina",
          LocalizedText("Lina", "Lina"),
          LocalizedText(
            "Tabriklayman! Biz nafaqat kafeni qutqardik, balki eng zo'r jamoaga aylandik. Echoes Harbor eshiklari doim ochiq!",
            "We did it! We saved Aunt Evelyn's legacy, exposed the sabotage, and built the harbor's brightest bistro!",
          ),
        ),
      ),
    ),
  )

  fun task(id: String): RestorationTask? = restorationTasks.find { it.id == id }

  val initialFixedOrders: List<StoryOrder> = listOf(
    StoryOrder(
      id = "ord_init_1",
      characterName = LocalizedText("Usta Sem", "Sam"),
      characterId = "sam",
      quote = LocalizedText(
        "Ish boshlashdan oldin bir piyola issiq espresso ichaylik!",
        "A hot espresso will get us moving!",
      ),
      requiredItemIds = listOf("cof_2"),
      rewardCoins = 16,
      rewardStars = 1,
    ),
    StoryOrder(
      id = "ord_init_2",
      characterName = LocalizedText("Muxbir Klara", "Clara"),
      characterId = "clara",
      quote = LocalizedText(
        "Grilda pishgan yangi baliq bormi?",
        "Got any freshly grilled harbor fish?",
      ),
      requiredItemIds = listOf("sea_2"),
      rewardCoins = 18,
      rewardStars = 1,
    ),
    StoryOrder(
      id = "ord_init_3",
      characterName = LocalizedText("Oshpaz Marko", "Marco"),
      characterId = "marco",
      quote = LocalizedText(
        "Karamel latte va krevetka — tushlik uchun!",
        "A caramel latte and fresh shrimp for tasting!",
      ),
      requiredItemIds = listOf("cof_3", "sea_1"),
      rewardCoins = 28,
      rewardStars = 2,
      rewardGems = 2,
    ),
  )

  private val orderCharacters = listOf(
    Triple("sam", LocalizedText("Usta Sem", "Sam"), LocalizedText("Ta'mir ishlari uchun kuch kerak!", "Need fuel for the repairs!")),
    Triple("clara", LocalizedText("Muxbir Klara", "Clara"), LocalizedText("Maqolam uchun zo'r tushlik!", "Fuel for my front-page story!")),
    Triple("marco", LocalizedText("Oshpaz Marko", "Marco"), LocalizedText("Ta'mini tekshirib ko'raylik!", "Let's taste-test this recipe!")),
    Triple("lina", LocalizedText("Mehmon Maya", "Guest Maya"), LocalizedText("Bu yerning taomlari eng mazali!", "Best bistro on the pier!")),
  )

  fun createOrder(orderNumber: Int, unlockedChains: Set<ItemChain>, completedTasks: Int): StoryOrder {
    val tierCap = when {
      completedTasks >= 8 -> 6
      completedTasks >= 5 -> 5
      completedTasks >= 2 -> 4
      else -> 3
    }
    val availableChains = unlockedChains.filter {
      it == ItemChain.COFFEE || it == ItemChain.SEAFOOD || it == ItemChain.DECOR
    }.ifEmpty { listOf(ItemChain.COFFEE) }

    val firstChain = availableChains[orderNumber % availableChains.size]
    val maxForChain = if (firstChain == ItemChain.DECOR) tierCap.coerceAtMost(5) else tierCap
    val firstLevel = (2 + (orderNumber % (maxForChain - 1).coerceAtLeast(1))).coerceIn(2, maxForChain)
    val firstId = chainItemId(firstChain, firstLevel)

    val reqs = mutableListOf(firstId)
    if (orderNumber % 2 == 1 && availableChains.size > 1) {
      val secondChain = availableChains[(orderNumber + 1) % availableChains.size]
      val secondMax = if (secondChain == ItemChain.DECOR) 3 else 4
      val secondLevel = (1 + (orderNumber % 3)).coerceIn(1, secondMax.coerceAtMost(tierCap))
      reqs += chainItemId(secondChain, secondLevel)
    }

    val totalValue = reqs.sumOf { item(it).sellValue }
    val stars = (reqs.sumOf { item(it).level } / 2).coerceIn(1, 5)
    val gems = if (reqs.size > 1 || firstLevel >= 4) 2 else 0
    val char = orderCharacters[orderNumber % orderCharacters.size]

    return StoryOrder(
      id = "ord_$orderNumber",
      characterName = char.second,
      characterId = char.first,
      quote = char.third,
      requiredItemIds = reqs,
      rewardCoins = (totalValue * 2 + 12).coerceAtLeast(16),
      rewardStars = stars,
      rewardGems = gems,
    )
  }

  private fun chainItemId(chain: ItemChain, level: Int): String =
    when (chain) {
      ItemChain.COFFEE -> "cof_$level"
      ItemChain.SEAFOOD -> "sea_$level"
      ItemChain.DECOR -> "dec_$level"
      else -> "cof_2"
    }

  fun initialBoard(): List<BoardTile> {
    val tiles = MutableList(GameState.BOARD_SIZE) { index -> BoardTile(index = index) }

    // Unlocked generators in the middle
    tiles[19] = BoardTile(19, itemId = "gen_coffee_1")
    tiles[22] = BoardTile(22, itemId = "gen_seafood_1")

    // Starter items right in the middle so the player immediately merges AND cracks adjacent crates!
    tiles[14] = BoardTile(14, itemId = "cof_1")
    tiles[15] = BoardTile(15, itemId = "cof_1")
    tiles[20] = BoardTile(20, itemId = "sea_1")
    tiles[21] = BoardTile(21, itemId = "sea_1")

    // Sealed cardboard crates right next to starter merges (tiles 8, 9, 16, 26, 27)
    tiles[8] = BoardTile(8, itemId = "coin_1", sealedCrate = true)
    tiles[9] = BoardTile(9, itemId = "cof_2", sealedCrate = true)
    tiles[16] = BoardTile(16, itemId = "gem_1", sealedCrate = true)
    tiles[26] = BoardTile(26, itemId = "energy_1", sealedCrate = true)
    tiles[27] = BoardTile(27, itemId = "sea_2", sealedCrate = true)

    // Cobwebbed edge items unlocked by merging matching items onto them
    tiles[0] = BoardTile(0, itemId = "coin_2", cobwebbed = true)
    tiles[5] = BoardTile(5, itemId = "star_1", cobwebbed = true)
    tiles[11] = BoardTile(11, itemId = "cof_3", cobwebbed = true)
    tiles[30] = BoardTile(30, itemId = "sea_3", cobwebbed = true)
    tiles[36] = BoardTile(36, itemId = "gem_1", cobwebbed = true)
    tiles[41] = BoardTile(41, itemId = "star_1", cobwebbed = true)

    return tiles
  }

  fun initialState(nowMs: Long = System.currentTimeMillis()): GameState {
    val board = initialBoard()
    val discovered = board.filter { !it.sealedCrate }.mapNotNull { it.itemId }.toSet()
    return GameState(
      tiles = board,
      backpack = emptyList(),
      energy = 60,
      maxEnergy = 60,
      lastEnergyTickMs = nowMs,
      coins = 60,
      gems = 25,
      stars = 1,
      xp = 0,
      playerLevel = 1,
      activeOrders = initialFixedOrders,
      completedOrderCount = 0,
      completedTaskIds = emptySet(),
      decorChoices = emptyMap(),
      discoveredItemIds = discovered,
      lastBanner = LocalizedText(
        "Bir xil buyumlarni birlashtiring — yonidagi qutilar ham ochiladi!",
        "Merge matching items — adjacent sealed crates will crack open!",
      ),
    )
  }
}
