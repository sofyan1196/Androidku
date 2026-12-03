package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.core.formatDateId
import com.example.data.model.DataVisibility
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.model.JournalEntry
import com.example.data.model.LoveMessage
import com.example.data.model.Recipe
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.model.WeeklyMealPlan
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SageSuccess
import com.example.ui.viewmodel.MediaHomeJournalViewModel

private val DAY_LABELS = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

@Composable
fun MyHomeScreen(
    family: Family,
    listsState: UiState<List<ShoppingList>>,
    itemsState: UiState<List<ShoppingItem>>,
    recipesState: UiState<List<Recipe>>,
    mealPlansState: UiState<List<WeeklyMealPlan>>,
    viewModel: MediaHomeJournalViewModel,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedListId by remember { mutableStateOf<String?>(null) }
    var showAddListDialog by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showAddRecipeDialog by remember { mutableStateOf(false) }
    var editingDayPlan by remember { mutableStateOf<Pair<Int, WeeklyMealPlan?>?>(null) }

    val lists = (listsState as? UiState.Success)?.data.orEmpty()
    val allItems = (itemsState as? UiState.Success)?.data.orEmpty()
    val effectiveListId = selectedListId ?: lists.firstOrNull()?.id

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "My Home",
                subtitle = "Belanja, resep & perencana menu mingguan",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (selectedTab != 2) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) {
                            if (effectiveListId == null) showAddListDialog = true else showAddItemDialog = true
                        } else {
                            showAddRecipeDialog = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Belanja", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Resep", maxLines = 1) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Menu Minggu", maxLines = 1) })
            }

            when (selectedTab) {
                0 -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(lists, key = { it.id }) { list ->
                                FilterChip(
                                    selected = list.id == effectiveListId,
                                    onClick = { selectedListId = list.id },
                                    label = { Text(list.title) }
                                )
                            }
                        }
                        TextButton(onClick = { showAddListDialog = true }) {
                            Text("+ Daftar")
                        }
                    }

                    when (itemsState) {
                        is UiState.Loading -> LoadingStateBox()
                        is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(itemsState.message) }
                        is UiState.Success -> {
                            val filteredItems = itemsState.data.filter {
                                effectiveListId == null || it.listId == effectiveListId
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.applyShoppingTemplates(
                                                familyId = family.id,
                                                memberUids = family.memberUids,
                                                existingListId = effectiveListId,
                                                existingItems = allItems
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("home_shopping_template_button")
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Isi Template Belanja Dapur & Alshamira")
                                    }
                                }
                                if (filteredItems.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            title = "Daftar belanja masih kosong",
                                            description = "Ketuk tombol template di atas untuk mengisi daftar belanja bulanan secara instan."
                                        )
                                    }
                                } else {
                                    items(filteredItems, key = { it.id }) { item ->
                                        SoftBlushCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = { viewModel.toggleShoppingItem(item) }
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (item.checked) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                    contentDescription = null,
                                                    tint = if (item.checked) SageSuccess else MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                                                    )
                                                    Text(
                                                        text = "Jumlah: ${item.quantity}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(onClick = { viewModel.deleteShoppingItem(item.id) }) {
                                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus barang")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    when (recipesState) {
                        is UiState.Loading -> LoadingStateBox()
                        is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(recipesState.message) }
                        is UiState.Success -> {
                            val recipes = recipesState.data
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.applyRecipeTemplates(
                                                familyId = family.id,
                                                memberUids = family.memberUids,
                                                existingRecipes = recipes
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("home_recipe_template_button")
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Isi Resep Favorit MPASI & Rumahan")
                                    }
                                }
                                if (recipes.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            title = "Belum ada resep tersimpan",
                                            description = "Ketuk tombol template di atas untuk mengisi resep MPASI Alshamira & masakan keluarga."
                                        )
                                    }
                                } else {
                                    items(recipes, key = { it.id }) { recipe ->
                                        SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StatusPill(label = "${recipe.category} • ${recipe.prepMinutes} mnt")
                                                Row {
                                                    IconButton(onClick = {
                                                        viewModel.sendIngredientsToShopping(
                                                            familyId = family.id,
                                                            memberUids = family.memberUids,
                                                            existingListId = effectiveListId,
                                                            existingItems = allItems,
                                                            ingredients = recipe.ingredients
                                                        )
                                                    }) {
                                                        Icon(
                                                            Icons.Filled.AddShoppingCart,
                                                            contentDescription = "Kirim bahan ke belanja",
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    IconButton(onClick = { viewModel.toggleRecipeFavorite(recipe) }) {
                                                        Icon(
                                                            imageVector = if (recipe.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                                            contentDescription = "Favorit",
                                                            tint = MaterialTheme.colorScheme.secondary
                                                        )
                                                    }
                                                }
                                            }
                                            Text(recipe.title, style = MaterialTheme.typography.titleMedium)
                                            if (recipe.ingredients.isNotEmpty()) {
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = "Bahan: ${recipe.ingredients.joinToString(", ")}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            if (recipe.steps.isNotEmpty()) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = "Cara: ${recipe.steps.joinToString(" → ")}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    when (mealPlansState) {
                        is UiState.Loading -> LoadingStateBox()
                        is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(mealPlansState.message) }
                        is UiState.Success -> {
                            val plansByDay = mealPlansState.data.associateBy { it.dayIndex }
                            val allWeekIngredients = mealPlansState.data.flatMap { it.ingredients }.distinct()
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    SoftBlushCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.RestaurantMenu, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Perencana Menu 1 Minggu", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "Atur menu harian & MPASI Alshamira, lalu kirim bahan langsung ke Daftar Belanja.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.applyWeeklyMealTemplates(
                                                        familyId = family.id,
                                                        memberUids = family.memberUids
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("home_meal_template_button")
                                            ) {
                                                Text("Template 7 Hari", maxLines = 1)
                                            }
                                            Button(
                                                onClick = {
                                                    viewModel.sendIngredientsToShopping(
                                                        familyId = family.id,
                                                        memberUids = family.memberUids,
                                                        existingListId = effectiveListId,
                                                        existingItems = allItems,
                                                        ingredients = allWeekIngredients
                                                    )
                                                },
                                                enabled = allWeekIngredients.isNotEmpty(),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Kirim Bahan", maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                items(DAY_LABELS.indices.toList()) { dayIdx ->
                                    val dayLabel = DAY_LABELS[dayIdx]
                                    val plan = plansByDay[dayIdx]
                                    SoftBlushCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { editingDayPlan = dayIdx to plan }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(label = dayLabel, icon = Icons.Filled.RestaurantMenu)
                                            Row {
                                                if (plan != null && plan.ingredients.isNotEmpty()) {
                                                    IconButton(onClick = {
                                                        viewModel.sendIngredientsToShopping(
                                                            familyId = family.id,
                                                            memberUids = family.memberUids,
                                                            existingListId = effectiveListId,
                                                            existingItems = allItems,
                                                            ingredients = plan.ingredients
                                                        )
                                                    }) {
                                                        Icon(
                                                            Icons.Filled.AddShoppingCart,
                                                            contentDescription = "Kirim bahan hari $dayLabel",
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                IconButton(onClick = { editingDayPlan = dayIdx to plan }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Ubah menu $dayLabel")
                                                }
                                            }
                                        }
                                        if (plan == null) {
                                            Text(
                                                text = "Belum diatur — ketuk untuk pilih menu hari $dayLabel.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            if (plan.breakfast.isNotBlank()) {
                                                Text("Pagi: ${plan.breakfast}", style = MaterialTheme.typography.bodyMedium)
                                            }
                                            if (plan.lunchMpasi.isNotBlank()) {
                                                Text(
                                                    "Siang & MPASI: ${plan.lunchMpasi}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (plan.dinner.isNotBlank()) {
                                                Text("Malam: ${plan.dinner}", style = MaterialTheme.typography.bodyMedium)
                                            }
                                            if (plan.ingredients.isNotEmpty()) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = "Bahan: ${plan.ingredients.joinToString(", ")}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingDayPlan?.let { (dayIdx, existingPlan) ->
        val dayLabel = DAY_LABELS[dayIdx]
        var breakfast by remember(dayIdx, existingPlan) { mutableStateOf(existingPlan?.breakfast ?: "") }
        var lunchMpasi by remember(dayIdx, existingPlan) { mutableStateOf(existingPlan?.lunchMpasi ?: "") }
        var dinner by remember(dayIdx, existingPlan) { mutableStateOf(existingPlan?.dinner ?: "") }
        var ingredientsCsv by remember(dayIdx, existingPlan) {
            mutableStateOf(existingPlan?.ingredients?.joinToString(", ") ?: "")
        }

        AlertDialog(
            onDismissRequest = { editingDayPlan = null },
            title = { Text("Atur Menu Hari $dayLabel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = breakfast, onValueChange = { breakfast = it }, label = { Text("Menu Pagi / Sarapan") }, singleLine = true)
                    OutlinedTextField(value = lunchMpasi, onValueChange = { lunchMpasi = it }, label = { Text("Siang & MPASI Alshamira") }, singleLine = true)
                    OutlinedTextField(value = dinner, onValueChange = { dinner = it }, label = { Text("Menu Malam") }, singleLine = true)
                    OutlinedTextField(value = ingredientsCsv, onValueChange = { ingredientsCsv = it }, label = { Text("Bahan Belanja (pisahkan koma)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveMealPlan(
                        familyId = family.id,
                        memberUids = family.memberUids,
                        dayIndex = dayIdx,
                        dayLabel = dayLabel,
                        breakfast = breakfast,
                        lunchMpasi = lunchMpasi,
                        dinner = dinner,
                        ingredientsCsv = ingredientsCsv
                    )
                    editingDayPlan = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editingDayPlan = null }) { Text("Batal") }
            }
        )
    }

    if (showAddListDialog) {
        var title by remember { mutableStateOf("") }
        var store by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddListDialog = false },
            title = { Text("Buat Daftar Belanja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama Daftar") }, singleLine = true)
                    OutlinedTextField(value = store, onValueChange = { store = it }, label = { Text("Toko / Pasar (opsional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addShoppingList(family.id, family.memberUids, title, store)
                        showAddListDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddListDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddItemDialog && effectiveListId != null) {
        var name by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = { Text("Tambah Barang Belanja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Barang") }, singleLine = true)
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Jumlah & Satuan") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addShoppingItem(family.id, family.memberUids, effectiveListId, name, qty, "Rumah")
                        showAddItemDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddItemDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddRecipeDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("MPASI") }
        var prepText by remember { mutableStateOf("25") }
        var ingredients by remember { mutableStateOf("") }
        var steps by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddRecipeDialog = false },
            title = { Text("Tambah Resep Keluarga") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama Masakan") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori (MPASI / Rumahan)") }, singleLine = true)
                    OutlinedTextField(
                        value = prepText, onValueChange = { prepText = it.filter { c -> c.isDigit() } },
                        label = { Text("Waktu Masak (menit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = ingredients, onValueChange = { ingredients = it }, label = { Text("Bahan (satu per baris)") })
                    OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text("Langkah (satu per baris)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addRecipe(
                            family.id, family.memberUids, title,
                            prepText.toLongOrNull() ?: 20L, category, ingredients, steps
                        )
                        showAddRecipeDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddRecipeDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun LoveCornerScreen(
    family: Family,
    member: FamilyMember,
    loveMessagesState: UiState<List<LoveMessage>>,
    viewModel: MediaHomeJournalViewModel,
    onOpenCoupleChat: () -> Unit = {},
    onBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "Love Corner",
                subtitle = "Apresiasi & catatan hangat Sofyan & Himmatul",
                onBack = onBack,
                actions = {
                    TextButton(onClick = onOpenCoupleChat) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = "Buka Chat Berdua",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Chat Berdua")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.testTag("love_add_fab")
            ) {
                Icon(Icons.Filled.Favorite, contentDescription = "Kirim catatan cinta")
            }
        }
    ) { innerPadding ->
        when (loveMessagesState) {
            is UiState.Loading -> Column(Modifier.padding(innerPadding)) { LoadingStateBox() }
            is UiState.Error -> Column(Modifier.padding(innerPadding).padding(16.dp)) { ErrorStateCard(loveMessagesState.message) }
            is UiState.Success -> {
                val messages = loveMessagesState.data
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Love Corner masih menanti pesan pertama",
                                description = "Kirimkan ucapan terima kasih, doa, atau kejutan manis untuk pasangan tercinta."
                            )
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            SoftBlushCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = if (msg.pinned) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                onClick = {
                                    if (!msg.readByPartner && msg.createdBy != member.uid) {
                                        viewModel.markLoveRead(msg.id)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(label = msg.mood)
                                    IconButton(onClick = { viewModel.toggleLovePin(msg) }) {
                                        Icon(
                                            imageVector = if (msg.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = "Sematkan pesan"
                                        )
                                    }
                                }
                                Text(
                                    text = "\"${msg.message}\"",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Dari ${msg.senderName} • ${if (msg.readByPartner) "Sudah dibaca" else "Baru"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var text by remember { mutableStateOf("") }
        var mood by remember { mutableStateOf("Bersyukur") }
        val moods = listOf("Bersyukur", "Rindu", "Bangga", "Sayang")

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tulis Catatan Cinta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(moods) { m ->
                            FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
                        }
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Pesan untuk pasangan") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.sendLoveMessage(
                            family.id, family.memberUids, member.displayName, text, mood
                        )
                        showAddDialog = false
                    },
                    enabled = text.isNotBlank()
                ) { Text("Kirim") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun MyJournalScreen(
    family: Family,
    currentUserId: String,
    journalState: UiState<List<JournalEntry>>,
    viewModel: MediaHomeJournalViewModel,
    onBack: () -> Unit
) {
    var filterVisibility by remember { mutableStateOf<DataVisibility?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "My Journal",
                subtitle = "Refleksi pribadi (terenkripsi akses pemilik) & bersama",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tulis jurnal")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterVisibility == null,
                    onClick = { filterVisibility = null },
                    label = { Text("Semua") }
                )
                FilterChip(
                    selected = filterVisibility == DataVisibility.PRIVATE,
                    onClick = { filterVisibility = DataVisibility.PRIVATE },
                    label = { Text("Pribadi") }
                )
                FilterChip(
                    selected = filterVisibility == DataVisibility.FAMILY,
                    onClick = { filterVisibility = DataVisibility.FAMILY },
                    label = { Text("Keluarga") }
                )
            }

            when (journalState) {
                is UiState.Loading -> LoadingStateBox()
                is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(journalState.message) }
                is UiState.Success -> {
                    val entries = journalState.data.filter {
                        filterVisibility == null || it.visibility == filterVisibility!!.name
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (entries.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "Belum ada tulisan jurnal",
                                    description = "Tuliskan pikiran, rasa syukur, atau doa Anda. Catatan Pribadi hanya dapat dibaca oleh Anda sendiri."
                                )
                            }
                        } else {
                            items(entries, key = { it.id }) { entry ->
                                val isPrivate = entry.visibility == DataVisibility.PRIVATE.name
                                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(label = "${entry.mood} • ${if (isPrivate) "Pribadi" else "Keluarga"}")
                                            if (isPrivate) {
                                                Icon(
                                                    Icons.Filled.Lock,
                                                    contentDescription = "Pribadi",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        if (entry.createdBy == currentUserId) {
                                            IconButton(onClick = { viewModel.deleteJournalEntry(entry.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus jurnal")
                                            }
                                        }
                                    }
                                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        formatDateId(entry.entryDateMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(entry.content, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var mood by remember { mutableStateOf("Tenang") }
        var visibility by remember { mutableStateOf(DataVisibility.PRIVATE) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tulis Jurnal Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true)
                    OutlinedTextField(value = mood, onValueChange = { mood = it }, label = { Text("Suasana Hati") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DataVisibility.entries.forEach { vis ->
                            FilterChip(
                                selected = visibility == vis,
                                onClick = { visibility = vis },
                                label = { Text(if (vis == DataVisibility.PRIVATE) "Pribadi" else "Keluarga") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Isi Catatan") },
                        minLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addJournalEntry(
                            family.id, family.memberUids, title, content, mood, visibility
                        )
                        showAddDialog = false
                    },
                    enabled = title.isNotBlank() && content.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Batal") } }
        )
    }
}
