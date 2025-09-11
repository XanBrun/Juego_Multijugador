
package com.tuapp.rolmultijugador

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuapp.rolmultijugador.models.Monster
import com.tuapp.rolmultijugador.ui.theme.RolmultijugadorTheme
import java.io.InputStream

class BestiaryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val monsters = loadMonsters()
        setContent {
            RolmultijugadorTheme {
                BestiaryScreen(monsters = monsters)
            }
        }
    }

    private fun loadMonsters(): List<Monster> {
        val jsonStream: InputStream = assets.open("bestiary.json")
        val json = jsonStream.bufferedReader().use { it.readText() }
        return Monster.fromJson(json)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BestiaryScreen(monsters: List<Monster>) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Bestiary") }) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.padding(paddingValues),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(monsters) { monster ->
                MonsterCard(monster = monster)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun MonsterCard(monster: Monster) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(monster.name, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text("HP: ${monster.hp} | Attack: ${monster.attack} | Defense: ${monster.defense}",
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}
