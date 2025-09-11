
package com.tuapp.rolmultijugador

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuapp.rolmultijugador.models.PlayerCharacter
import com.tuapp.rolmultijugador.ui.theme.RolmultijugadorTheme
import kotlinx.coroutines.launch

class GameActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RolmultijugadorTheme {
                // Dummy data for now. In a real app, this would come from an intent or ViewModel.
                val player = PlayerCharacter("Hero", 100, 15, 10)
                val enemy = PlayerCharacter("Goblin", 50, 10, 5)
                GameScreen(player = player, enemy = enemy)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(player: PlayerCharacter, enemy: PlayerCharacter) {
    var playerHp by remember { mutableStateOf(player.hp) }
    var enemyHp by remember { mutableStateOf(enemy.hp) }
    val gameLog = remember { mutableStateListOf("Combat starts!") }
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val isGameOver by remember { derivedStateOf { playerHp <= 0 || enemyHp <= 0 } }

    fun addToLog(message: String) {
        gameLog.add(message)
        coroutineScope.launch {
            lazyListState.animateScrollToItem(gameLog.size - 1)
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Combat") }) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            CharacterStatus(name = player.name, hp = playerHp, maxHp = player.hp)
            Spacer(modifier = Modifier.height(16.dp))
            CharacterStatus(name = enemy.name, hp = enemyHp, maxHp = enemy.hp)
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(state = lazyListState, modifier = Modifier.weight(1f)) {
                items(gameLog) { message ->
                    Text(message)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = {
                        // Player attacks
                        val damage = (player.attack - enemy.defense).coerceAtLeast(1)
                        enemyHp -= damage
                        addToLog("Player attacks ${enemy.name} for $damage damage.")

                        // Enemy retaliates if not dead
                        if (enemyHp > 0) {
                            val enemyDamage = (enemy.attack - player.defense).coerceAtLeast(1)
                            playerHp -= enemyDamage
                            addToLog("${enemy.name} retaliates for $enemyDamage damage.")
                        }
                    },
                    enabled = !isGameOver,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Attack")
                }
            }
            if (isGameOver) {
                val message = if (playerHp <= 0) "You have been defeated!" else "You win!"
                Text(message, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CharacterStatus(name: String, hp: Int, maxHp: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(name, style = MaterialTheme.typography.titleLarge)
            LinearProgressIndicator(
                progress = { (hp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            )
            Text("$hp / $maxHp HP", modifier = Modifier.align(Alignment.End))
        }
    }
}
