package com.example.echoesmanor.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.echoesmanor.game.AppLanguage
import com.example.echoesmanor.game.GameCatalog
import com.example.echoesmanor.game.GameState
import com.example.echoesmanor.game.ItemChain
import com.example.echoesmanor.game.ItemDef
import com.example.echoesmanor.game.LocalizedText
import com.example.echoesmanor.ui.theme.ForestPrimary
import com.example.echoesmanor.ui.theme.InkDark
import com.example.echoesmanor.ui.theme.InkMuted
import com.example.echoesmanor.ui.theme.IvorySurface
import com.example.echoesmanor.ui.theme.SandSurface
import com.example.echoesmanor.ui.theme.TerracottaAccent

@Composable
fun MergeGuideScreen(
  state: GameState,
  onResetGame: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.language
  var confirmReset by remember { mutableStateOf(false) }

  val chainSections = listOf(
    ItemChain.COFFEE to LocalizedText("Qahva va Shirinliklar", "Coffee & Bakery"),
    ItemChain.SEAFOOD to LocalizedText("Dengiz Taomlari", "Seafood & Grill"),
    ItemChain.DECOR to LocalizedText("Sohil Bezaklari", "Coastal Decor"),
    ItemChain.GENERATOR to LocalizedText("Generatorlar (Lv1 → Lv2)", "Generators (Lv1 → Lv2)"),
    ItemChain.REWARD to LocalizedText("Mukofotlar", "Reward Chains"),
  )

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 12.dp),
    contentPadding = PaddingValues(vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      HowToPlayCard(lang = lang, discoveredCount = state.discoveredItemIds.size)
    }

    chainSections.forEach { (chain, title) ->
      val itemsInChain = GameCatalog.items.filter { it.chain == chain }
      item(key = chain.name) {
        ChainCard(
          title = title.get(lang),
          items = itemsInChain,
          discoveredIds = state.discoveredItemIds,
          lang = lang,
        )
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = IvorySurface,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, Color(0xFFDDCFB8), RoundedCornerShape(14.dp)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = LocalizedText("O'yinni qaytadan boshlash", "Reset Progress").get(lang),
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              color = InkDark,
            )
            Text(
              text = LocalizedText(
                "Barcha saqlangan jarayonni tozalaydi.",
                "Clears saved board, backpack, and story progress.",
              ).get(lang),
              fontSize = 11.sp,
              color = InkMuted,
            )
          }
          Button(
            onClick = { confirmReset = true },
            colors = ButtonDefaults.buttonColors(containerColor = TerracottaAccent),
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text = LocalizedText("Tozalash", "Reset").get(lang),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }

  if (confirmReset) {
    AlertDialog(
      onDismissRequest = { confirmReset = false },
      title = { Text(LocalizedText("O'yinni qayta boshlaysizmi?", "Reset Echoes Harbor?").get(lang)) },
      text = {
        Text(
          LocalizedText(
            "Doska, sumka va kafe tiklash jarayoni boshlang'ich holatga qaytadi.",
            "Your board, backpack, and bistro renovation progress will restart.",
          ).get(lang),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            confirmReset = false
            onResetGame()
          },
          colors = ButtonDefaults.buttonColors(containerColor = TerracottaAccent),
        ) {
          Text(LocalizedText("Ha, boshlash", "Yes, Reset").get(lang))
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmReset = false }) {
          Text(LocalizedText("Bekor qilish", "Cancel").get(lang))
        }
      },
    )
  }
}

@Composable
private fun HowToPlayCard(
  lang: AppLanguage,
  discoveredCount: Int,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = IvorySurface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, Color(0xFFDDCFB8), RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = LocalizedText("Qanday o'ynaladi?", "How to Play").get(lang),
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          color = ForestPrimary,
        )
        Surface(color = SandSurface, shape = RoundedCornerShape(8.dp)) {
          Text(
            text = LocalizedText(
              "Kashfiyot: $discoveredCount/${GameCatalog.items.size}",
              "Discovered: $discoveredCount/${GameCatalog.items.size}",
            ).get(lang),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkDark,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      val tips = listOf(
        LocalizedText(
          "1. Generatorni 2 marta bosib taom tayyorlang (1 ⚡) va bir xil taomlarni birlashtiring.",
          "1. Double-tap generators (1 ⚡) and merge identical dishes together.",
        ),
        LocalizedText(
          "2. Muhrlangan qutilar yonida birlashtirish qilsangiz, quti ochilib ichidagi sovg'a chiqadi!",
          "2. Merge next to Sealed Crates to crack them open and reveal hidden items!",
        ),
        LocalizedText(
          "3. Pufakchalarni (🫧) 💎 bilan oching yoki tangaga aylantiring; ortiqcha narsalarni 🎒 Sumkaga soling.",
          "3. Pop Bonus Bubbles (🫧) with 💎 or convert to coins; stash extras in your 🎒 Backpack.",
        ),
        LocalizedText(
          "4. Mijoz buyurtmalarini berib ⭐ yulduz yig'ing, kafeni bezang va dizayn uslubini tanlang!",
          "4. Serve customer orders for ⭐ Stars, uncover the mystery, and pick your Bistro styles!",
        ),
      )
      tips.forEach { tip ->
        Text(text = tip.get(lang), fontSize = 12.sp, color = InkDark)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChainCard(
  title: String,
  items: List<ItemDef>,
  discoveredIds: Set<String>,
  lang: AppLanguage,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = IvorySurface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, Color(0xFFDDCFB8), RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = InkDark)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items.forEachIndexed { idx, item ->
          val known = item.id in discoveredIds
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.width(64.dp),
            ) {
              if (known) {
                ItemToken(item = item, modifier = Modifier.size(46.dp))
              } else {
                Box(
                  modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SandSurface)
                    .border(1.dp, Color(0xFFD2C3AA), RoundedCornerShape(10.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(text = "?", fontWeight = FontWeight.Bold, color = InkMuted, fontSize = 18.sp)
                }
              }
              Text(
                text = if (known) item.name.get(lang) else "???",
                fontSize = 10.sp,
                color = if (known) InkDark else InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (idx < items.lastIndex && item.nextItemId != null) {
              Text(text = "→", fontSize = 14.sp, color = InkMuted)
            }
          }
        }
      }
    }
  }
}
