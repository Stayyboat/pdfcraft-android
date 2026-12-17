package io.github.artcraftandroid.pdfcraft.ui.home

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import com.yourname.pdftoolkit.domain.operations.PdfRedactor
import com.yourname.pdftoolkit.domain.operations.RedactionArea
import com.yourname.pdftoolkit.domain.operations.RedactionColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class RedactPreview(val bitmap: Bitmap, val pageCount: Int)

private data class NormalizedRedaction(
    val pageIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val pageWidth: Float,
    val pageHeight: Float,
)

/**
 * Area-based visible redaction. The imported PdfRedactor paints opaque boxes on top of content;
 * it does not remove the original text from the PDF content stream.
 */
@Composable
fun PdfRedactScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val redactor = remember { PdfRedactor() }

    var sourceUri by remember { mutableStateOf<Uri?>(null) }
    var sourceName by remember { mutableStateOf("document.pdf") }
    var pageIndex by remember { mutableStateOf(0) }
    var pageCount by remember { mutableStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pageSize by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var selection by remember { mutableStateOf<Rect?>(null) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var loading by remember { mutableStateOf(false) }
    var processing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val redactions = remember { mutableStateListOf<NormalizedRedaction>() }

    val openPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            sourceUri = uri
            sourceName = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && column >= 0) cursor.getString(column) else null
                }
            }.getOrNull() ?: "document.pdf"
            pageIndex = 0
            pageCount = 0
            pageBitmap = null
            pageSize = null
            selection = null
            redactions.clear()
            status = null
        }
    }

    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { outputUri ->
        val inputUri = sourceUri
        if (outputUri != null && inputUri != null && redactions.isNotEmpty()) {
            scope.launch {
                processing = true
                status = null
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val areas: List<RedactionArea> = redactions.map { box ->
                            redactor.createRedactionArea(
                                pageIndex = box.pageIndex,
                                left = box.left,
                                top = box.top,
                                right = box.right,
                                bottom = box.bottom,
                                pageWidth = box.pageWidth,
                                pageHeight = box.pageHeight,
                            )
                        }
                        val stream = context.contentResolver.openOutputStream(outputUri)
                            ?: error("Could not create the output PDF.")
                        stream.use {
                            redactor.redactAreas(
                                context = context,
                                inputUri = inputUri,
                                outputStream = it,
                                areas = areas,
                                color = RedactionColor.BLACK,
                                flattenAfterRedaction = false,
                            ).getOrThrow()
                        }
                    }
                }
                processing = false
                status = result.fold(
                    onSuccess = { "Saved PDF with ${it.areasRedacted} visible cover area(s)." },
                    onFailure = { "Could not redact PDF: ${it.localizedMessage ?: "Unknown error"}" },
                )
            }
        }
    }

    LaunchedEffect(sourceUri, pageIndex) {
        val uri = sourceUri ?: return@LaunchedEffect
        loading = true
        selection = null
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        require(pageIndex in 0 until renderer.pageCount) { "This page is unavailable." }
                        val page = renderer.openPage(pageIndex)
                        try {
                            val previewWidth = 1400
                            val previewHeight = max(1, (previewWidth.toFloat() * page.height / page.width).roundToInt())
                            val bitmap = Bitmap.createBitmap(previewWidth, previewHeight, Bitmap.Config.ARGB_8888)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            RedactPreview(bitmap, renderer.pageCount)
                        } finally {
                            page.close()
                        }
                    }
                } ?: error("Could not open this PDF.")
            }
        }
        loaded.onSuccess {
            pageBitmap = it.bitmap
            pageCount = it.pageCount
        }.onFailure {
            pageBitmap = null
            status = "Preview error: ${it.localizedMessage ?: "Could not render this page."}"
        }
        pageSize = redactor.getPageDimensions(context, uri, pageIndex)
        loading = false
    }

    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().background(c.background).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onNavigateBack) { Text("Back") }
            Text("Redact PDF", color = c.onBackground, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(
            "Choose a PDF, select a page, then drag over the area to cover. Add one or more areas before saving.",
            color = c.onSurfaceVariant,
            fontSize = 14.sp,
        )
        OutlinedButton(onClick = { openPdf.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (sourceUri == null) "Choose PDF" else "Change PDF")
        }
        if (sourceUri != null) {
            Text(sourceName, color = c.onBackground, fontWeight = FontWeight.Medium)
            if (pageCount > 0) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) }, enabled = pageIndex > 0) { Text("Previous") }
                    Text("Page ${pageIndex + 1} of $pageCount", color = c.onBackground)
                    OutlinedButton(onClick = { pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1) }, enabled = pageIndex < pageCount - 1) { Text("Next") }
                }
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val bitmap = pageBitmap
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "PDF page preview. Drag to select an area to cover.",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxWidth()
                            .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat())
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, c.outline, RoundedCornerShape(10.dp))
                            .pointerInput(bitmap) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        dragStart = start
                                        selection = Rect(start.x, start.y, start.x, start.y)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val start = dragStart ?: change.position
                                        val end = change.position
                                        selection = Rect(
                                            left = min(start.x, end.x),
                                            top = min(start.y, end.y),
                                            right = max(start.x, end.x),
                                            bottom = max(start.y, end.y),
                                        )
                                    },
                                    onDragEnd = { dragStart = null },
                                    onDragCancel = { dragStart = null },
                                )
                            }
                            .drawWithContent {
                                drawContent()
                                redactions.filter { it.pageIndex == pageIndex }.forEach { box ->
                                    drawRect(
                                        color = Color.Black.copy(alpha = 0.78f),
                                        topLeft = Offset(box.left * size.width, box.top * size.height),
                                        size = Size((box.right - box.left) * size.width, (box.bottom - box.top) * size.height),
                                    )
                                }
                                selection?.let { rect ->
                                    drawRect(
                                        color = Color.Red.copy(alpha = 0.30f),
                                        topLeft = Offset(rect.left, rect.top),
                                        size = Size(rect.width, rect.height),
                                    )
                                    drawRect(
                                        color = Color.Red,
                                        topLeft = Offset(rect.left, rect.top),
                                        size = Size(rect.width, rect.height),
                                        style = Stroke(width = 3.dp.toPx()),
                                    )
                                }
                            },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val rect = selection
                        val dimensions = pageSize
                        val bitmap = pageBitmap
                        if (rect != null && dimensions != null && bitmap != null && rect.width > 5f && rect.height > 5f) {
                            redactions.add(
                                NormalizedRedaction(
                                    pageIndex = pageIndex,
                                    left = (rect.left / bitmap.width).coerceIn(0f, 1f),
                                    top = (rect.top / bitmap.height).coerceIn(0f, 1f),
                                    right = (rect.right / bitmap.width).coerceIn(0f, 1f),
                                    bottom = (rect.bottom / bitmap.height).coerceIn(0f, 1f),
                                    pageWidth = dimensions.first,
                                    pageHeight = dimensions.second,
                                )
                            )
                            selection = null
                            status = null
                        }
                    },
                    enabled = selection != null && pageSize != null && !loading && !processing,
                    modifier = Modifier.weight(1f),
                ) { Text("Add selected area") }
                OutlinedButton(
                    onClick = { redactions.clear(); selection = null; status = null },
                    enabled = redactions.isNotEmpty(),
                ) { Text("Clear") }
            }
            Text("Selected areas: ${redactions.size}", color = c.onSurfaceVariant, fontSize = 13.sp)
            Button(
                onClick = { savePdf.launch(sourceName.substringBeforeLast('.') + "-redacted.pdf") },
                enabled = redactions.isNotEmpty() && !processing && !loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (processing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Apply and save PDF")
            }
        }
        Text(
            "Important: this tool draws black covers over the selected page areas. It does not erase the original text or images underneath, so it is visual redaction only and must not be used to hide confidential information.",
            color = c.error,
            fontSize = 13.sp,
            textAlign = TextAlign.Start,
        )
        status?.let { Text(it, color = if (it.startsWith("Could not") || it.startsWith("Preview error")) c.error else c.primary, fontSize = 13.sp) }
        Spacer(Modifier.height(12.dp))
    }
}
