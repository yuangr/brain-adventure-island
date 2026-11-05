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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Mascot
import com.example.model.MascotSpecies
import com.example.model.PetShopItem
import com.example.ui.components.MascotWidget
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
    onBuyItem: (PetShopItem) -> Boolean
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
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
                speechText = "小主人真棒！快用金币帮我换新装扮，我们一起冲击六年级大满贯！"
            )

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

            Spacer(modifier = Modifier.height(20.dp))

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
                    } else if (item.isRare) {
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
