package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CatalogCategory
import com.example.model.CatalogSubCategory
import com.example.model.CatalogValidationUtils
import com.example.model.Product
import com.example.ui.components.CATALOG_ICON_OPTIONS
import com.example.ui.components.CategoryVisualAvatar
import com.example.ui.components.catalogIconByName
import com.example.ui.theme.ZomatoEmerald
import com.example.util.ImageUtils
import com.example.viewmodel.EmoKartViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCategoriesManagementTab(
    vm: EmoKartViewModel,
    categories: List<CatalogCategory>,
    subCategories: List<CatalogSubCategory>,
    products: List<Product>
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, ACTIVE, INACTIVE
    var expandedCategoryId by remember { mutableStateOf<String?>(null) }

    var categoryModalTarget by remember { mutableStateOf<CatalogCategory?>(null) }
    var showCreateCategoryModal by remember { mutableStateOf(false) }

    var subModalTarget by remember { mutableStateOf<CatalogSubCategory?>(null) }
    var subModalDefaultParent by remember { mutableStateOf<CatalogCategory?>(null) }
    var showSubCategoryModal by remember { mutableStateOf(false) }

    var deleteCategoryTarget by remember { mutableStateOf<CatalogCategory?>(null) }
    var deactivateCategoryPrompt by remember { mutableStateOf<CatalogCategory?>(null) }

    val sortedCategories = remember(categories) { categories.sortedBy { it.sortOrder } }
    val filteredCategories = remember(sortedCategories, subCategories, searchQuery, statusFilter) {
        sortedCategories.filter { cat ->
            val matchesStatus = when (statusFilter) {
                "ACTIVE" -> cat.active
                "INACTIVE" -> !cat.active
                else -> true
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                cat.name.contains(q, ignoreCase = true) ||
                cat.slug.contains(q, ignoreCase = true) ||
                cat.code.contains(q, ignoreCase = true) ||
                subCategories.any { sub ->
                    sub.categoryCode.equals(cat.code, ignoreCase = true) && sub.name.contains(q, ignoreCase = true)
                }
            matchesStatus && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Categories & Subcategories", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Manage menu categories and nested subcategories. Active status updates immediately control what Customers and Vendors see.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            categoryModalTarget = null
                            showCreateCategoryModal = true
                        },
                        modifier = Modifier.testTag("admin_create_category_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create Category")
                    }
                    OutlinedButton(
                        onClick = {
                            subModalTarget = null
                            subModalDefaultParent = sortedCategories.firstOrNull()
                            showSubCategoryModal = true
                        },
                        enabled = sortedCategories.isNotEmpty(),
                        modifier = Modifier.testTag("admin_create_subcategory_btn")
                    ) {
                        Icon(Icons.Rounded.SubdirectoryArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create Subcategory")
                    }
                    OutlinedButton(
                        onClick = { vm.adminSeedSampleCategories() },
                        modifier = Modifier.testTag("admin_seed_categories_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Seed Samples")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search categories, slugs, or subcategories...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_categories_search")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = statusFilter == "ALL",
                        onClick = { statusFilter = "ALL" },
                        label = { Text("All (${categories.size})") }
                    )
                    FilterChip(
                        selected = statusFilter == "ACTIVE",
                        onClick = { statusFilter = "ACTIVE" },
                        label = { Text("Active (${categories.count { it.active }})") }
                    )
                    FilterChip(
                        selected = statusFilter == "INACTIVE",
                        onClick = { statusFilter = "INACTIVE" },
                        label = { Text("Inactive (${categories.count { !it.active }})") }
                    )
                }
            }
        }

        if (filteredCategories.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No categories found.", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Tap 'Seed Samples' to populate Food, Grocery, Bakery, Vegetables, Beverages (Hot Coffee, Cold Drinks, Juices), and Mains (Pizza, Burgers, Biryani), or create your own category.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filteredCategories, key = { _, cat -> cat.id }) { index, cat ->
                val childSubs = remember(subCategories, cat.code) {
                    subCategories.filter { it.categoryCode.equals(cat.code, ignoreCase = true) }
                        .sortedBy { it.sortOrder }
                }
                val productCount = remember(products, cat.code) {
                    products.count { it.category.equals(cat.code, ignoreCase = true) }
                }
                val isExpanded = expandedCategoryId == cat.id

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (cat.active) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_category_card_${cat.code}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CategoryVisualAvatar(
                                imageData = cat.imageData,
                                iconName = cat.iconName,
                                categoryCode = cat.code,
                                contentDescription = cat.name,
                                imageUrl = cat.imageUrl,
                                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        cat.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = if (cat.active) ZomatoEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            if (cat.active) "Active" else "Inactive",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (cat.active) ZomatoEmerald else MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    "/${cat.slug.ifBlank { CatalogValidationUtils.toSlug(cat.name) }} • Order #${cat.sortOrder}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!cat.description.isNullOrBlank()) {
                                    Text(
                                        cat.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    "${childSubs.size} Subcategories • $productCount Products",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = cat.active,
                                onCheckedChange = { nextActive ->
                                    if (!nextActive && childSubs.any { it.active }) {
                                        deactivateCategoryPrompt = cat
                                    } else {
                                        vm.adminToggleCategoryActive(cat, nextActive, cascadeToChildren = false)
                                    }
                                },
                                modifier = Modifier.testTag("cat_active_switch_${cat.code}")
                            )
                        }

                        // Action Row: Reorder, View Subcategories, Edit, Delete
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { vm.adminReorderCategory(cat, moveUp = true) },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move Up")
                                }
                                IconButton(
                                    onClick = { vm.adminReorderCategory(cat, moveUp = false) },
                                    enabled = index < filteredCategories.lastIndex
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move Down")
                                }
                                TextButton(onClick = { expandedCategoryId = if (isExpanded) null else cat.id }) {
                                    Text("Subs (${childSubs.size})", maxLines = 1, softWrap = false)
                                    Icon(
                                        if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        categoryModalTarget = cat
                                        showCreateCategoryModal = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit category")
                                }
                                IconButton(onClick = { deleteCategoryTarget = cat }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete category", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        // Nested Subcategories Drill-Down
                        if (isExpanded) {
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Subcategories under ${cat.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            subModalTarget = null
                                            subModalDefaultParent = cat
                                            showSubCategoryModal = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Sub", maxLines = 1, softWrap = false)
                                    }
                                }
                                if (childSubs.isEmpty()) {
                                    Text("No subcategories linked yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    childSubs.forEachIndexed { subIdx, sub ->
                                        val subProdCount = products.count {
                                            it.category.equals(cat.code, ignoreCase = true) &&
                                                it.subCategory?.equals(sub.name, ignoreCase = true) == true
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    CategoryVisualAvatar(
                                                        imageData = sub.imageData,
                                                        iconName = sub.iconName,
                                                        categoryCode = sub.categoryCode,
                                                        contentDescription = sub.name,
                                                        imageUrl = sub.imageUrl,
                                                        modifier = Modifier.size(38.dp).clip(CircleShape)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            sub.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            "/${sub.slug.ifBlank { CatalogValidationUtils.toSlug(sub.name) }} • $subProdCount items • ${if (sub.active) "Active" else "Inactive"}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IconButton(
                                                        onClick = { vm.adminReorderSubCategory(sub, childSubs, moveUp = true) },
                                                        enabled = subIdx > 0
                                                    ) {
                                                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move Up", modifier = Modifier.size(20.dp))
                                                    }
                                                    IconButton(
                                                        onClick = { vm.adminReorderSubCategory(sub, childSubs, moveUp = false) },
                                                        enabled = subIdx < childSubs.lastIndex
                                                    ) {
                                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move Down", modifier = Modifier.size(20.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            subModalTarget = sub
                                                            subModalDefaultParent = cat
                                                            showSubCategoryModal = true
                                                        }
                                                    ) {
                                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit subcategory", modifier = Modifier.size(20.dp))
                                                    }
                                                    IconButton(
                                                        onClick = { vm.adminDeleteSubCategory(sub.id) }
                                                    ) {
                                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete subcategory", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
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
        }
    }

    // Create / Edit Category Modal
    if (showCreateCategoryModal) {
        CategoryFormDialog(
            existing = categoryModalTarget,
            allCategories = categories,
            onDismiss = { showCreateCategoryModal = false },
            onSave = { code, name, slug, desc, icon, imgData, imgUrl, order, active ->
                vm.adminSaveCategory(
                    existingId = categoryModalTarget?.id,
                    code = code,
                    name = name,
                    iconName = icon,
                    imageData = imgData,
                    sortOrder = order,
                    active = active,
                    slug = slug,
                    description = desc,
                    imageUrl = imgUrl
                )
                showCreateCategoryModal = false
            }
        )
    }

    // Create / Edit Subcategory Modal
    if (showSubCategoryModal && sortedCategories.isNotEmpty()) {
        SubCategoryFormDialog(
            existing = subModalTarget,
            defaultParent = subModalDefaultParent ?: sortedCategories.first(),
            allCategories = sortedCategories,
            allSubCategories = subCategories,
            onDismiss = { showSubCategoryModal = false },
            onSave = { parent, name, slug, desc, icon, imgData, imgUrl, order, active ->
                vm.adminSaveSubCategory(
                    existingId = subModalTarget?.id,
                    categoryCode = parent.code,
                    categoryName = parent.name,
                    name = name,
                    iconName = icon,
                    imageData = imgData,
                    sortOrder = order,
                    active = active,
                    categoryId = parent.id,
                    slug = slug,
                    description = desc,
                    imageUrl = imgUrl
                )
                showSubCategoryModal = false
            }
        )
    }

    // Deactivate parent cascade prompt
    deactivateCategoryPrompt?.let { cat ->
        val activeChildCount = subCategories.count { it.categoryCode.equals(cat.code, ignoreCase = true) && it.active }
        AlertDialog(
            onDismissRequest = { deactivateCategoryPrompt = null },
            title = { Text("Deactivate '${cat.name}'?") },
            text = {
                Text("This category has $activeChildCount active subcategory(ies). Deactivating hides the category and its subcategories from Customer and Vendor menus.")
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminToggleCategoryActive(cat, active = false, cascadeToChildren = true)
                    deactivateCategoryPrompt = null
                }) { Text("Deactivate Category & Subcategories") }
            },
            dismissButton = {
                TextButton(onClick = { deactivateCategoryPrompt = null }) { Text("Cancel") }
            }
        )
    }

    // Delete parent category safe cascade prompt
    deleteCategoryTarget?.let { cat ->
        val childCount = subCategories.count { it.categoryCode.equals(cat.code, ignoreCase = true) }
        val linkedProducts = products.count { it.category.equals(cat.code, ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { deleteCategoryTarget = null },
            title = { Text("Delete Category '${cat.name}'?") },
            text = {
                Text(
                    "Linked subcategories: $childCount • Linked products: $linkedProducts.\nChoose whether to cascade-delete child subcategories or deactivate them safely."
                )
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        vm.adminDeleteCategoryWithCascade(cat, deleteChildren = true)
                        deleteCategoryTarget = null
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete + Subcategories") }
            },
            dismissButton = {
                Row {
                    if (childCount > 0) {
                        TextButton(onClick = {
                            vm.adminDeleteCategoryWithCascade(cat, deleteChildren = false)
                            deleteCategoryTarget = null
                        }) { Text("Keep Inactive Subs") }
                    }
                    TextButton(onClick = { deleteCategoryTarget = null }) { Text("Cancel") }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryFormDialog(
    existing: CatalogCategory?,
    allCategories: List<CatalogCategory>,
    onDismiss: () -> Unit,
    onSave: (
        code: String,
        name: String,
        slug: String,
        description: String?,
        iconName: String,
        imageData: String?,
        imageUrl: String?,
        sortOrder: Int,
        active: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var slug by remember(existing) { mutableStateOf(existing?.slug ?: "") }
    var slugManuallyEdited by remember(existing) { mutableStateOf(!existing?.slug.isNullOrBlank()) }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var imageUrl by remember(existing) { mutableStateOf(existing?.imageUrl ?: "") }
    var imageData by remember(existing) { mutableStateOf(existing?.imageData) }
    var iconName by remember(existing) { mutableStateOf(existing?.iconName ?: "Restaurant") }
    var sortOrder by remember(existing) { mutableStateOf((existing?.sortOrder ?: allCategories.size).toString()) }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }

    val isDuplicate = remember(name, allCategories, existing) {
        CatalogValidationUtils.hasDuplicateCategoryName(allCategories, name, excludeId = existing?.id)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { imageData = ImageUtils.encodeUriToBase64(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Category" else "Edit Category") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (!slugManuallyEdited) slug = CatalogValidationUtils.toSlug(it)
                    },
                    label = { Text("Category Name *") },
                    isError = isDuplicate,
                    supportingText = if (isDuplicate) { { Text("Duplicate category name exists") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("category_modal_name")
                )
                OutlinedTextField(
                    value = slug,
                    onValueChange = {
                        slugManuallyEdited = true
                        slug = it
                    },
                    label = { Text("URL Slug") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("Image URL (https://..., optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (imageData == null) "Pick Image" else "Image Ready ✓")
                    }
                    OutlinedTextField(
                        value = sortOrder,
                        onValueChange = { sortOrder = it.filter(Char::isDigit) },
                        label = { Text("Order") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(86.dp)
                    )
                }
                Text("Icon", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CATALOG_ICON_OPTIONS.forEach { (ic, vec) ->
                        FilterChip(
                            selected = iconName == ic,
                            onClick = { iconName = ic },
                            leadingIcon = { Icon(vec, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(ic) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active (visible to Customers & Vendors)", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedCode = existing?.code?.takeIf { it.isNotBlank() } ?: CatalogValidationUtils.toCategoryCode(name)
                    onSave(
                        resolvedCode,
                        name,
                        slug.ifBlank { CatalogValidationUtils.toSlug(name) },
                        description.takeIf { it.isNotBlank() },
                        iconName,
                        imageData,
                        imageUrl.takeIf { it.isNotBlank() },
                        sortOrder.toIntOrNull() ?: 0,
                        active
                    )
                },
                enabled = name.trim().length >= 2 && !isDuplicate
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubCategoryFormDialog(
    existing: CatalogSubCategory?,
    defaultParent: CatalogCategory,
    allCategories: List<CatalogCategory>,
    allSubCategories: List<CatalogSubCategory>,
    onDismiss: () -> Unit,
    onSave: (
        parent: CatalogCategory,
        name: String,
        slug: String,
        description: String?,
        iconName: String,
        imageData: String?,
        imageUrl: String?,
        sortOrder: Int,
        active: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var selectedParent by remember(existing, defaultParent) {
        mutableStateOf(
            allCategories.firstOrNull { it.code.equals(existing?.categoryCode, ignoreCase = true) } ?: defaultParent
        )
    }
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var slug by remember(existing) { mutableStateOf(existing?.slug ?: "") }
    var slugManuallyEdited by remember(existing) { mutableStateOf(!existing?.slug.isNullOrBlank()) }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var imageUrl by remember(existing) { mutableStateOf(existing?.imageUrl ?: "") }
    var imageData by remember(existing) { mutableStateOf(existing?.imageData) }
    var iconName by remember(existing) { mutableStateOf(existing?.iconName ?: "Category") }
    var sortOrder by remember(existing) { mutableStateOf((existing?.sortOrder ?: 0).toString()) }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }

    val isDuplicate = remember(name, selectedParent, allSubCategories, existing) {
        CatalogValidationUtils.hasDuplicateSubCategoryName(
            subCategories = allSubCategories,
            parentCategoryCode = selectedParent.code,
            candidateName = name,
            excludeId = existing?.id
        )
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { imageData = ImageUtils.encodeUriToBase64(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Subcategory" else "Edit Subcategory") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Parent Category *", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    allCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedParent.id == cat.id,
                            onClick = { selectedParent = cat },
                            label = { Text(cat.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (!slugManuallyEdited) slug = CatalogValidationUtils.toSlug(it)
                    },
                    label = { Text("Subcategory Name *") },
                    isError = isDuplicate,
                    supportingText = if (isDuplicate) { { Text("Duplicate name under ${selectedParent.name}") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("subcategory_modal_name")
                )
                OutlinedTextField(
                    value = slug,
                    onValueChange = {
                        slugManuallyEdited = true
                        slug = it
                    },
                    label = { Text("URL Slug") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("Image URL (https://..., optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (imageData == null) "Pick Image" else "Image Ready ✓")
                    }
                    OutlinedTextField(
                        value = sortOrder,
                        onValueChange = { sortOrder = it.filter(Char::isDigit) },
                        label = { Text("Order") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(86.dp)
                    )
                }
                Text("Icon", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CATALOG_ICON_OPTIONS.forEach { (ic, vec) ->
                        FilterChip(
                            selected = iconName == ic,
                            onClick = { iconName = ic },
                            leadingIcon = { Icon(vec, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(ic) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active (visible under ${selectedParent.name})", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedParent,
                        name,
                        slug.ifBlank { CatalogValidationUtils.toSlug(name) },
                        description.takeIf { it.isNotBlank() },
                        iconName,
                        imageData,
                        imageUrl.takeIf { it.isNotBlank() },
                        sortOrder.toIntOrNull() ?: 0,
                        active
                    )
                },
                enabled = name.trim().length >= 2 && !isDuplicate
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
