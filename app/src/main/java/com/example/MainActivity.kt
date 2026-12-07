package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.StudioRepository
import com.example.engine.CanvasBitmapRenderer
import com.example.model.DesignCategory
import com.example.ui.screens.CutoutLabScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.FolioCraftTheme
import com.example.viewmodel.CutoutViewModel
import com.example.viewmodel.EditorViewModel
import com.example.viewmodel.StudioViewModel
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data class TemplatesRoute(val openOnline: Boolean = false)

@Serializable
data class CutoutLabRoute(
    val filePath: String? = null,
    val drawableName: String? = null,
    val fromEditor: Boolean = false,
    val replaceSelectedLayer: Boolean = false
)

@Serializable
data class EditorRoute(
    val projectId: String? = null,
    val templateId: String? = null,
    val blankCategory: String? = null,
    val initialCutoutPath: String? = null
)

private data class TopLevelDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: Any,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            FolioCraftTheme(darkTheme = true) {
                FolioCraftApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolioCraftApp() {
    val context = LocalContext.current
    val repository = remember(context) { StudioRepository(context.applicationContext) }
    val studioViewModel: StudioViewModel = viewModel(factory = StudioViewModel.provideFactory(repository))
    val savedProjects by studioViewModel.savedProjects.collectAsStateWithLifecycle()
    val onlineTemplatesState by studioViewModel.onlineTemplatesState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val topLevelDestinations = remember {
        listOf(
            TopLevelDestination(
                label = "Studio",
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                route = HomeRoute,
                testTag = "nav_home"
            ),
            TopLevelDestination(
                label = "Templates",
                selectedIcon = Icons.Rounded.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard,
                route = TemplatesRoute(),
                testTag = "nav_templates"
            ),
            TopLevelDestination(
                label = "Cutout Lab",
                selectedIcon = Icons.Rounded.AutoFixHigh,
                unselectedIcon = Icons.Outlined.AutoFixHigh,
                route = CutoutLabRoute(),
                testTag = "nav_cutout"
            )
        )
    }

    val showChrome = currentDest?.hasRoute<EditorRoute>() != true &&
        !(currentDest?.hasRoute<CutoutLabRoute>() == true &&
            backStackEntry?.toRoute<CutoutLabRoute>()?.fromEditor == true)

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (showChrome) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Brush,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "FolioCraft",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        modifier = Modifier.statusBarsPadding()
                    )
                }
            },
            bottomBar = {
                if (showChrome && !isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = when (dest.route) {
                                is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                is TemplatesRoute -> currentDest?.hasRoute<TemplatesRoute>() == true
                                is CutoutLabRoute -> currentDest?.hasRoute<CutoutLabRoute>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = when (dest.route) {
                                is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                is TemplatesRoute -> currentDest?.hasRoute<TemplatesRoute>() == true
                                is CutoutLabRoute -> currentDest?.hasRoute<CutoutLabRoute>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            savedProjects = savedProjects,
                            onCreateBlank = { cat ->
                                navController.navigate(EditorRoute(blankCategory = cat.name))
                            },
                            onOpenTemplate = { tpl ->
                                navController.navigate(EditorRoute(templateId = tpl.id))
                            },
                            onOpenProject = { projectId ->
                                navController.navigate(EditorRoute(projectId = projectId))
                            },
                            onDuplicateProject = { summary ->
                                studioViewModel.duplicateProject(summary)
                            },
                            onDeleteProject = { id ->
                                studioViewModel.deleteProject(id)
                            },
                            onOpenTemplatesTab = { navigateTopLevel(TemplatesRoute()) },
                            onOpenOnlineGallery = {
                                navController.navigate(TemplatesRoute(openOnline = true))
                            },
                            onOpenCutoutLab = { navigateTopLevel(CutoutLabRoute()) }
                        )
                    }

                    composable<TemplatesRoute> { entry ->
                        val args = entry.toRoute<TemplatesRoute>()
                        TemplatesScreen(
                            isWideScreen = isWideScreen,
                            onlineState = onlineTemplatesState,
                            initialOnlineTab = args.openOnline,
                            onFetchOnlineTemplates = { cat, query ->
                                studioViewModel.fetchOnlineTemplates(cat, query)
                            },
                            onEnsureOnlineLoaded = { cat ->
                                studioViewModel.ensureOnlineTemplatesLoaded(cat)
                            },
                            onSelectTemplate = { tpl ->
                                navController.navigate(EditorRoute(templateId = tpl.id))
                            },
                            onCreateBlank = { cat ->
                                navController.navigate(EditorRoute(blankCategory = cat.name))
                            }
                        )
                    }

                    composable<CutoutLabRoute> { entry ->
                        val args = entry.toRoute<CutoutLabRoute>()
                        val cutoutVm: CutoutViewModel = viewModel(
                            factory = CutoutViewModel.provideFactory(context, repository)
                        )
                        LaunchedEffect(args.filePath, args.drawableName) {
                            when {
                                !args.filePath.isNullOrBlank() -> cutoutVm.loadFromFilePath(args.filePath, "Layer Photo")
                                !args.drawableName.isNullOrBlank() -> {
                                    val resId = CanvasBitmapRenderer.resolveDrawableRes(args.drawableName)
                                    if (resId != null) cutoutVm.loadSampleDrawable(resId, "Layer Photo")
                                }
                            }
                        }

                        CutoutLabScreen(
                            viewModel = cutoutVm,
                            openedFromEditor = args.fromEditor,
                            onNavigateBack = if (args.fromEditor) {
                                { navController.popBackStack() }
                            } else null,
                            onUseCutoutInDesign = { filePath ->
                                if (args.fromEditor) {
                                    navController.previousBackStackEntry?.savedStateHandle?.set(
                                        "cutout_result_path",
                                        filePath
                                    )
                                    navController.previousBackStackEntry?.savedStateHandle?.set(
                                        "cutout_replace_layer",
                                        args.replaceSelectedLayer
                                    )
                                    navController.popBackStack()
                                } else {
                                    navController.navigate(
                                        EditorRoute(
                                            blankCategory = DesignCategory.GRAPHIC.name,
                                            initialCutoutPath = filePath
                                        )
                                    )
                                }
                            }
                        )
                    }

                    composable<EditorRoute> { entry ->
                        val args = entry.toRoute<EditorRoute>()
                        val editorVm: EditorViewModel = viewModel(
                            factory = EditorViewModel.provideFactory(context, repository)
                        )

                        LaunchedEffect(entry.id) {
                            editorVm.loadProjectOrTemplate(
                                projectId = args.projectId,
                                templateId = args.templateId,
                                blankCategoryName = args.blankCategory,
                                initialCutoutPath = args.initialCutoutPath
                            )
                        }

                        val cutoutResultPath by entry.savedStateHandle
                            .getStateFlow<String?>("cutout_result_path", null)
                            .collectAsStateWithLifecycle()

                        LaunchedEffect(cutoutResultPath) {
                            cutoutResultPath?.let { path ->
                                val shouldReplace = entry.savedStateHandle.get<Boolean>("cutout_replace_layer") == true
                                if (shouldReplace) {
                                    editorVm.replaceSelectedImageWithFile(path, isCutout = true)
                                } else {
                                    editorVm.addImageFromFile(path, isCutout = true, label = "Cutout Subject")
                                }
                                entry.savedStateHandle.remove<String>("cutout_result_path")
                                entry.savedStateHandle.remove<Boolean>("cutout_replace_layer")
                            }
                        }

                        EditorScreen(
                            viewModel = editorVm,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenCutoutLabForNewLayer = {
                                navController.navigate(
                                    CutoutLabRoute(fromEditor = true, replaceSelectedLayer = false)
                                )
                            },
                            onOpenCutoutLabForImageLayer = { imgLayer ->
                                navController.navigate(
                                    CutoutLabRoute(
                                        filePath = imgLayer.localFilePath,
                                        drawableName = imgLayer.drawableName,
                                        fromEditor = true,
                                        replaceSelectedLayer = true
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
