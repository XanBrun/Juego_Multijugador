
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
import androidx.compose.ui.unit.dp
import com.tuapp.rolmultijugador.models.Item
import com.tuapp.rolmultijugador.ui.theme.RolmultijugadorTheme
import java.io.InputStream

class StoreActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val items = loadItems()
        setContent {
            RolmultijugadorTheme {
                StoreScreen(items = items)
            }
        }
    }

    private fun loadItems(): List<Item> {
        val jsonStream: InputStream = assets.open("items.json")
        val json = jsonStream.bufferedReader().use { it.readText() }
        return Item.fromJson(json)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(items: List<Item>) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Store") }) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.padding(paddingValues),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(items) { item ->
                ItemCard(item = item)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun ItemCard(item: Item) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(item.name, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Category: ${item.category} | Power: ${item.power}",
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}
