package es.cristcd.taskcompanion.ui.screen.version

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import es.cristcd.taskcompanion.filter.ColumnDefinition
import es.cristcd.taskcompanion.redmine.model.IssueListAnalytics
import es.cristcd.taskcompanion.redmine.model.RedmineIssue
import es.cristcd.taskcompanion.tracker.SettingsCache
import es.cristcd.taskcompanion.ui.Screen
import es.cristcd.taskcompanion.ui.common.FullscreenLoading
import es.cristcd.taskcompanion.ui.common.PriorityIcon
import es.cristcd.taskcompanion.ui.common.StatusBadge
import es.cristcd.taskcompanion.util.popBackStackIfResumed
import ir.ehsannarmani.compose_charts.PieChart
import ir.ehsannarmani.compose_charts.RowChart
import ir.ehsannarmani.compose_charts.models.AnimationMode
import ir.ehsannarmani.compose_charts.models.BarProperties
import ir.ehsannarmani.compose_charts.models.Bars
import ir.ehsannarmani.compose_charts.models.Pie
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import org.jetbrains.compose.resources.painterResource
import task_companion.composeapp.generated.resources.*
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime


@OptIn(ExperimentalTime::class, ExperimentalMaterial3Api::class)
@Composable
fun VersionScreen(id: Long, navController: NavHostController, viewmodel: VersionViewmodel = viewModel { VersionViewmodel() }) {
    LaunchedEffect(id) {
        viewmodel.loadVersion(id)
    }

    val state = viewmodel.version.collectAsState()
    val query = viewmodel.query.collectAsState()
    when (val result = state.value) {
        is VersionResult.Loading -> FullscreenLoading(onCancel = { navController.popBackStackIfResumed() })
        is VersionResult.Ok -> Version(result, query.value, navController, viewmodel::toggleFollowVersion, viewmodel::updateColumnSelection, viewmodel::updateQuery)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Version(
    version: VersionResult.Ok,
    query: String,
    navController: NavHostController,
    onFollowVersion: () -> Unit,
    onColumnVisibilityChange: (ColumnDefinition) -> Unit = {},
    onQueryChange: (String) -> Unit = {},
) {
    var showChartsDialog by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val scrollState = scrollBehavior.state
    val appBarExpanded by remember {
        // app bar expanded state
        // collapsedFraction 1f = collapsed
        // collapsedFraction 0f = expanded
        derivedStateOf { scrollState.collapsedFraction < 0.9f }
    }
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumTopAppBar(
                title = {
                    Row(horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(version.version.name, style = MaterialTheme.typography.titleMedium)
                            if (appBarExpanded) {
                                Column {
                                    Text("- Tareas: ${version.analytics.totalIssues}", style = MaterialTheme.typography.labelMedium)
                                    Text("- Story points: ${version.analytics.totalStoryPoints}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        if (appBarExpanded) {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp), contentAlignment = Alignment.BottomEnd) {
                                PieIssuesByStatus(version.analytics)
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStackIfResumed() }) {
                        Icon(painterResource(Res.drawable.arrow_back_24px), contentDescription = null)
                    }
                },
                actions = {
                    FollowButton(version.following, onFollowVersion)
                    var expanded by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        IconButton(onClick = { expanded = !expanded }) {
                            Icon(painterResource(Res.drawable.more_vert_24px), contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Desglose tareas") },
                                onClick = { showChartsDialog = true}
                            )
                        }
                    }
                },
                expandedHeight = 180.dp,
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        val padding = PaddingValues(
            top = innerPadding.calculateTopPadding() + 8.dp,
            bottom = innerPadding.calculateBottomPadding() + 8.dp,
            start = 8.dp,
            end = 8.dp
        )
        Column(Modifier.padding(padding)) {
            if (showChartsDialog) {
                BasicAlertDialog(onDismissRequest = { showChartsDialog = false }, modifier = Modifier.width( 1000.dp)) {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                        Column {
                            var selectedTabIndex by remember { mutableStateOf(0) }
                            PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                                Tab(
                                    selected = selectedTabIndex == 0,
                                    onClick = { selectedTabIndex = 0 },
                                    text = { Text("Por asignación") },
                                )
                                Tab(
                                    selected = selectedTabIndex == 1,
                                    onClick = { selectedTabIndex = 1 },
                                    text = { Text("Por categoría") },
                                )
                            }
                            Box(modifier = Modifier.padding(24.dp)) {
                                if (selectedTabIndex == 0) {
                                    RowChartByAssigned(version.analytics)
                                } else if (selectedTabIndex == 1) {
                                    RowChartByCategory(version.analytics)
                                }
                            }
                        }
                    }
                }
            }

            val issues = version.issueList.collectAsLazyPagingItems()
            IssueTable(
                issues,
                version.resultColumns,
                query = query,
                onColumnVisibilityChange = onColumnVisibilityChange,
                onClick = { issue -> navController.navigate(Screen.Issue(issue.id)) },
                onQueryChange = onQueryChange,
            )
        }
    }
}

@Composable
fun FollowButton(following: Boolean, onClick: () -> Unit) {
    val icon = if (following) Res.drawable.visibility_24px else Res.drawable.visibility_off_24px
    IconButton(onClick = onClick) {
        Icon(painterResource(icon), contentDescription = null)
    }
}

@Composable
fun PieIssuesByStatus(analytics: IssueListAnalytics, showLabels: Boolean = true) {
    val issuePie by remember {
        mutableStateOf(analytics.byStatus.map { (status, count) ->
            val color = status?.id?.let { SettingsCache.getStatus(it)?.color } ?: Color.DarkGray
            Pie(label = status?.name, data = count.toDouble() / (analytics.totalIssues.toDouble()), color = color)
        })
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        PieChart(
            modifier = Modifier.size(100.dp),
            data = issuePie,
            spaceDegree = 2f,
            style = Pie.Style.Stroke(width = 20.dp),
        )
        if (showLabels) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                issuePie.forEach {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(it.color))
                        Text(it.label ?: "", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun RowChartByAssigned(analytics: IssueListAnalytics) {
    val assignedChart by remember {
        mutableStateOf(analytics.byAssigned.sortedBy { it.id?.id }.map { (assigned, count, sp) ->
            Bars(
                assigned?.name ?: "No asignado",
                listOf(
                    Bars.Data(label = "Count",  value = count.toDouble(), color = SolidColor(Color(0xff89ce94))),
                    Bars.Data(label = "SP",  value = sp.toDouble(), color = SolidColor(Color(0xff7d5ba6))),
                )
            )
        })
    }
    if (assignedChart.isNotEmpty()) {
        RowChart(
            modifier = Modifier.size(500.dp).padding(horizontal = 22.dp),
            data = assignedChart,
            barProperties = BarProperties(
                cornerRadius = Bars.Data.Radius.Rectangle(topRight = 2.dp, topLeft = 2.dp),
                spacing = 3.dp,
                thickness = 8.dp
            ),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            ),
            animationMode = AnimationMode.Together()
        )
    }
}

@Composable
fun RowChartByCategory(analytics: IssueListAnalytics) {
    val categoryChart by remember {
        mutableStateOf(analytics.byCategory.sortedBy { it.id?.id }.map { (assigned, count, sp) ->
            Bars(
                assigned?.name ?: "Sin categoria",
                listOf(
                    Bars.Data(label = "Count",  value = count.toDouble(), color = SolidColor(Color(0xff89ce94))),
                    Bars.Data(label = "SP",  value = sp.toDouble(), color = SolidColor(Color(0xff7d5ba6))),
                )
            )
        })
    }
    if (categoryChart.isNotEmpty()) {
        RowChart(
            modifier = Modifier.size(500.dp).padding(horizontal = 22.dp),
            data = categoryChart,
            barProperties = BarProperties(
                cornerRadius = Bars.Data.Radius.Rectangle(topRight = 2.dp, topLeft = 2.dp),
                spacing = 3.dp,
                thickness = 8.dp
            ),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            ),
            animationMode = AnimationMode.Together()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun IssueTable(
    issues: LazyPagingItems<RedmineIssue>,
    columnDefinitions: List<ColumnDefinition> = emptyList(),
    query: String = "",
    onColumnVisibilityChange: (ColumnDefinition) -> Unit = {},
    onClick: (RedmineIssue) -> Unit,
    onQueryChange: ((String) -> Unit)? = null,
) {
    val columnWidths = remember { mutableStateMapOf<Int, Int>() }
    val visibleColumns = remember(columnDefinitions) {
        derivedStateOf {
            columnDefinitions.filter { it.visibleIndex != null }
                .sortedBy { it.visibleIndex }
        }
    }
    LazyColumn(Modifier.background(MaterialTheme.colorScheme.surfaceContainer)) {
        item {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface), verticalAlignment = Alignment.CenterVertically) {
                if (onQueryChange != null) {
                    val queryState = rememberTextFieldState(query)
                    LaunchedEffect(queryState) {
                        snapshotFlow { queryState.text.toString() }
                            .debounce(300.milliseconds)
                            .collect { onQueryChange(it) }
                    }
                    OutlinedTextField(
                        modifier = Modifier.padding(8.dp).weight(1f).height(38.dp),
                        shape = MaterialTheme.shapes.medium,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        state = queryState,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        leadingIcon = { Icon(painterResource(Res.drawable.search_24px), contentDescription = null, modifier = Modifier.height(20.dp)) },
                        trailingIcon = {
                            if (query.isNotBlank()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    content = {
                                        Icon(painterResource(Res.drawable.cancel_24px), contentDescription = null, modifier = Modifier.height(20.dp))
                                    })
                            }
                        },
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }

                var expandColumnSettings by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expandColumnSettings,
                    onExpandedChange = { expandColumnSettings = it },
                ) {
                    IconButton(onClick = { expandColumnSettings = true }) {
                        Icon(painterResource(Res.drawable.table_edit_24px), contentDescription = null)
                    }
                    ExposedDropdownMenu(
                        expanded = expandColumnSettings,
                        onDismissRequest = { expandColumnSettings = false },
                        modifier = Modifier.width(IntrinsicSize.Min)
                    ) {
                        columnDefinitions.sortedWith(compareBy<ColumnDefinition, Int?>(nullsLast()) { it.visibleIndex }.thenBy { it.label.lowercase() })
                            .forEachIndexed { index, option ->
                                val selected = option.visibleIndex != null
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    selected = selected,
                                    shapes = MenuDefaults.itemShape(index, columnDefinitions.size),
                                    trailingIcon = {
                                        if (selected) {
                                            Icon(painterResource(Res.drawable.visibility_24px), contentDescription = null)
                                        } else {
                                            Icon(
                                                painterResource(Res.drawable.visibility_off_24px),
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    onClick = {
                                        val newIndex =
                                            if (selected) null else columnDefinitions.count { it.visibleIndex != null }
                                        onColumnVisibilityChange(option.copy(visibleIndex = newIndex))
                                    }
                                )
                            }
                    }

                }
            }
        }
        item {
            Column {
                Row(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(modifier = Modifier.widthPx(columnWidths[0] ?: 0).padding(start = 2.dp), text = "Estado", style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    Text(modifier = Modifier.widthPx(columnWidths[1] ?: 0), text = "", style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    Text(modifier = Modifier.weight(1f), text = "Asunto", style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    visibleColumns.value.forEachIndexed { index, definition ->
                        Text(
                            modifier = Modifier.width(IntrinsicSize.Min).fillMaxHeight()
                                .maxWidthForColumn(columnWidths, 2 + index),
                            text = definition.label,
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                HorizontalDivider()
            }
        }
        items(issues.itemCount, key = { issues.itemKey { it.id }}) { idx ->
            val issue = issues[idx]
            if (issue != null) {
                Column {
                    Row(
                        Modifier.clickable(onClick = { onClick(issue) }).padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.widthIn(0.dp, 80.dp).maxWidthForColumn(columnWidths, 0)) {
                            StatusBadge(issue.status)
                        }
                        Box(Modifier.maxWidthForColumn(columnWidths, 1)) {
                            PriorityIcon(issue.priority.name)
                        }
                        Text(
                            modifier = Modifier.weight(1f),
                            text = issue.subject,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        visibleColumns.value.forEachIndexed { index, definition ->
                            Box(Modifier.widthIn(max = 80.dp).maxWidthForColumn(columnWidths, 2+index)) {
                                Text(
                                    definition.content(issue),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
        if (issues.loadState.append == LoadState.Loading || issues.loadState.refresh == LoadState.Loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(40.dp).clip(MaterialTheme.shapes.medium).background(
                    MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = 2.dp
                    )
                }
            }
        }
    }
}

fun Modifier.maxWidthForColumn(columnWidths: SnapshotStateMap<Int, Int>, idx: Int) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)


    val existingWidth = columnWidths[idx] ?: 0
    val maxWidth = maxOf(existingWidth, placeable.width)

    columnWidths[idx] = maxWidth

    layout(width = maxWidth, height = placeable.height) {
        placeable.placeRelative(0, 0)
    }
}

fun Modifier.widthPx(px: Int) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)

    layout(width = px, height = placeable.height) {
        placeable.placeRelative(0, 0)
    }
}


