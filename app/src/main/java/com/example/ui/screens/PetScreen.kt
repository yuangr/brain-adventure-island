package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CurrencyType
import com.example.model.Mascot
import com.example.model.MascotSpecies
import com.example.model.PetShopItem
import com.example.model.PowerUpType
import com.example.ui.components.MascotWidget
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky

@Composable
fun PetScreen(
    mascot: Mascot,
    coins: Int,
    shopItems: List<PetShopItem>,
    onSwitchSpecies: (MascotSpecies) -> Unit,
    onEquipItem: (PetShopItem) -> Unit,
    onBuyItem: (PetShopItem) -> Boolean,
    diamonds: Int = 0,
    powerUpCounts: Map<PowerUpType, Int> = emptyMap(),
    onFeedMascot: () -> Boolean = { false },
    onPetMascot: () -> Int = { mascot.moodScore },
    onBuyPowerUp: (PowerUpType) -> Boolean = { false },
    onOpenBlindBox: () -> String? = { null }
) {
    var interactionFeedback by remember { mutableStateOf<String?>(null) }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .padding(16.dp)
                .testTag("pet_screen")
        ) {
        item {
            // Screen Title
            Text(
                text = "🐾 萌宠乐园 · 守护兽小屋",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = PrimarySun
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "通关答题升级萌宠，用赚取的金币为萌宠装扮状元帽与神兵道具！",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Main Mascot Card
            MascotWidget(
                mascot = mascot,
                speechText = interactionFeedback ?: "我的学科专长：【${mascot.species.perkDescription}】！喂我吃零食可以提升心情值哦~"
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Mood Bar & Pet Interaction Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF5)),
                border = androidx.compose.foundation.BorderStroke(1.dp, JoyYellow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "😊 萌宠心情值：${mascot.moodScore}/100",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                        Text(
                            text = if (mascot.moodScore >= 80) "✨ 心情加成：经验+10%" else "达到80心情激活经验加成",
                            fontSize = 10.sp,
                            color = if (mascot.moodScore >= 80) CorrectGreen else Color.Gray
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (mascot.moodScore / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = if (mascot.moodScore >= 80) CorrectGreen else PrimarySun,
                        trackColor = Color(0xFFEEEEEE)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (onFeedMascot()) {
                                    interactionFeedback = "🥕 啊呜真香！心情值 +15，成长值 +20！"
                                } else {
                                    interactionFeedback = "🪙 金币不足 15 枚，先去闯关赚金币吧！"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("🥕 喂食 (🪙15)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val m = onPetMascot()
                                interactionFeedback = "👋 蹭蹭主人好开心！当前心情值：$m/100"
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("👋 摸摸头", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Switch Companion Section
            Text(
                text = "切换专属萌宠伙伴",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MascotSpecies.entries.forEach { sp ->
                    val isSelected = mascot.species == sp
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) PrimarySun.copy(alpha = 0.15f) else Color.White
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) PrimarySun else Color(0xFFE0E0E0)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSwitchSpecies(sp) }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = sp.avatarEmoji, fontSize = 28.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sp.mascotName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) PrimarySun else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = sp.title,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Diamond Supply & Blind Box Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "💎 钻石道具补给站",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "我的钻石: 💎 $diamonds",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DiamondBlue
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            PowerUpType.entries.forEach { pType ->
                val cnt = powerUpCounts[pType] ?: 0
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3FAFF)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DiamondBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = pType.iconEmoji, fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "${pType.displayName}（拥有 $cnt 个）", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(text = pType.description, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = {
                                if (onBuyPowerUp(pType)) {
                                    interactionFeedback = "已兑换 ${pType.iconEmoji} ${pType.displayName}！闯关时可点击激活~"
                                }
                            },
                            enabled = diamonds >= pType.diamondPrice,
                            colors = ButtonDefaults.buttonColors(containerColor = DiamondBlue),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("💎 ${pType.diamondPrice}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Diamond Mystery Blind Box
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFFB300)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "🎁", fontSize = 30.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "神秘钻石盲盒", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                        Text(text = "有机会直接开出钻石限定装扮或道具大礼包！", fontSize = 10.sp, color = Color(0xFF795548))
                    }
                    Button(
                        onClick = {
                            val msg = onOpenBlindBox()
                            if (msg != null) interactionFeedback = msg
                        },
                        enabled = diamonds >= 8,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("💎 8 抽奖", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Shop Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🎒 状元道具商铺",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "我的金币: 🪙 $coins",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE65100)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Shop items list
        items(shopItems) { item ->
            val isEquipped = (item.category in listOf("帽子", "头饰") && mascot.equippedHat == item.name) ||
                    (item.category == "道具" && mascot.equippedProp == item.name) ||
                    (item.category in listOf("光环", "披风", "配饰") && mascot.equippedAura == item.name)

            val cardBorder = if (item.isRare) {
                androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFFB300))
            } else {
                androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEEEEEE))
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (item.isRare) Color(0xFFFFFDF5) else Color.White
                ),
                border = cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = if (item.isRare) 3.dp else 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (item.isRare) Color(0xFFFFE082).copy(alpha = 0.5f) else JoyYellow.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = item.iconEmoji, fontSize = 26.sp)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (item.isRare) Color(0xFFFFF3E0) else SecondarySky.copy(alpha = 0.15f)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (item.isRare) "✨ 稀有装扮" else item.category,
                                    fontSize = 10.sp,
                                    color = if (item.isRare) Color(0xFFE65100) else SecondarySky,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.description,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Purchase / Equip Button
                    if (isEquipped) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE8F5E9))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(text = "佩戴中 ✨", fontSize = 12.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                        }
                    } else if (item.isOwned) {
                        Button(
                            onClick = { onEquipItem(item) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (item.isRare) Color(0xFFFF9800) else SecondarySky
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(text = "穿戴", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (item.isRare && item.currencyType == CurrencyType.COINS) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFEDE7F6))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "每日挑战专属",
                                fontSize = 10.sp,
                                color = Color(0xFF5E35B1),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (item.currencyType == CurrencyType.DIAMONDS) {
                        Button(
                            onClick = { onBuyItem(item) },
                            enabled = diamonds >= item.price,
                            colors = ButtonDefaults.buttonColors(containerColor = DiamondBlue),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(text = "💎 ${item.price}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { onBuyItem(item) },
                            enabled = coins >= item.price,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(text = "🪙 ${item.price}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    }
}
