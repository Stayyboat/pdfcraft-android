package io.github.artcraftandroid.pdfcraft.ui.home

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yourname.pdftoolkit.BuildConfig as ToolkitBuildConfig
import com.yourname.pdftoolkit.ui.navigation.Screen as ToolkitScreen
import com.yourname.pdftoolkit.ui.screens.*
import com.yourname.pdftoolkit.ui.screens.imposition.PrintImpositionStudioScreen

/**
 * Hosts the imported PDF operations inside PDF Pro's existing activity and visual flow.
 *
 * This deliberately does not start Pdf_Tools' MainActivity or display its own Tools home page.
 * Each card in PDF Pro's Tools tab starts directly at the requested operation screen.
 */
@Composable
fun PdfToolkitFeatureHost(
    route: String,
    modifier: Modifier = Modifier,
    onExit: () -> Unit,
    onOpenPdf: (Uri, String) -> Unit,
) {
    val navController = rememberNavController()
    val goBack: () -> Unit = remember(navController, onExit) {
        {
            if (!navController.popBackStack()) onExit()
        }
    }

    BackHandler { goBack() }

    val startRoute = remember(route) {
        when (route) {
            // These two destinations declare optional SAF URI/name query arguments.
            "compress" -> "compress?uri=&name="
            "watermark" -> "watermark?uri=&name="
            else -> route
        }
    }

    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = modifier,
    ) {
        composable(ToolkitScreen.Merge.route) {
            MergeScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Split.route) {
            SplitScreen(onNavigateBack = goBack)
        }
        composable(
            route = "compress?uri={uri}&name={name}",
            arguments = listOf(
                navArgument("uri") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("name") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { entry ->
            val uriText = entry.arguments?.getString("uri").orEmpty()
            val name = entry.arguments?.getString("name").orEmpty()
            CompressScreen(
                onNavigateBack = goBack,
                initialUri = uriText.takeIf { it.isNotEmpty() }?.let(Uri::parse),
                initialName = name.takeIf { it.isNotEmpty() }?.let(Uri::decode),
            )
        }
        composable(ToolkitScreen.Convert.route) {
            ConvertScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.PdfToImage.route) {
            PdfToImageScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Extract.route) {
            ExtractScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Rotate.route) {
            RotateScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Security.route) {
            SecurityScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Metadata.route) {
            MetadataScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.PageNumber.route) {
            PageNumberScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Organize.route) {
            OrganizeScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Reorder.route) {
            ReorderScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Unlock.route) {
            UnlockScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Repair.route) {
            RepairScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.HtmlToPdf.route) {
            HtmlToPdfScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.ExtractText.route) {
            ExtractTextScreen(onNavigateBack = goBack)
        }
        composable(
            route = "watermark?uri={uri}&name={name}",
            arguments = listOf(
                navArgument("uri") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("name") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { entry ->
            val uriText = entry.arguments?.getString("uri").orEmpty()
            val name = entry.arguments?.getString("name").orEmpty()
            WatermarkScreen(
                onNavigateBack = goBack,
                initialUri = uriText.takeIf { it.isNotEmpty() }?.let(Uri::parse),
                initialName = name.takeIf { it.isNotEmpty() }?.let(Uri::decode),
            )
        }
        composable(ToolkitScreen.Flatten.route) {
            FlattenScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.InvertPdf.route) {
            InvertPdfScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.CropPdf.route) {
            CropPdfScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.SignPdf.route) {
            SignPdfScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.FillForms.route) {
            FillFormsScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.Annotate.route) {
            AnnotationScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.ScanToPdf.route) {
            ScanToPdfScreen(onNavigateBack = goBack)
        }
        composable(ToolkitScreen.DocToPdf.route) {
            DocToPdfScreen(
                onNavigateBack = goBack,
                onOpenPdfViewer = { uri, name -> onOpenPdf(uri, name) },
            )
        }
        composable(
            route = ToolkitScreen.DocViewer.route,
            arguments = listOf(
                navArgument("uri") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("name") { type = NavType.StringType; nullable = true; defaultValue = "Document" },
            ),
        ) { entry ->
            val uriText = entry.arguments?.getString("uri").orEmpty()
            val name = entry.arguments?.getString("name") ?: "Document"
            if (uriText.isEmpty()) {
                goBack()
            } else {
                DocxViewerScreen(
                    uriString = Uri.decode(uriText),
                    displayName = Uri.decode(name),
                    onNavigateBack = goBack,
                    onOpenPdfViewer = { uri, pdfName -> onOpenPdf(uri, pdfName) },
                )
            }
        }
        if (ToolkitBuildConfig.HAS_OCR) {
            composable(ToolkitScreen.Ocr.route) {
                OcrScreen(onNavigateBack = goBack)
            }
        }
        composable(
            route = ToolkitScreen.ImageTools.route,
            arguments = listOf(
                navArgument("operation") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = "resize"
                },
            ),
        ) { entry ->
            val operation = entry.arguments?.getString("operation") ?: "resize"
            ImageToolsScreen(initialOperation = operation, onNavigateBack = goBack)
        }
        composable(ToolkitScreen.PrintStudio.route) {
            PrintImpositionStudioScreen(onBack = goBack)
        }
        composable("pdf_redact") {
            PdfRedactScreen(onNavigateBack = goBack)
        }
    }
}
