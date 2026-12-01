package com.example.itemtrace.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.itemtrace.data.Item
import com.example.itemtrace.data.ItemRepository
import com.example.itemtrace.data.itemCategories
import com.example.itemtrace.utils.ImageUtils
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReportItemScreen(

    ownerId: String,

    initialType: String,

    repository: ItemRepository,

    onBack: () -> Unit,

    onPublished: () -> Unit

) {

    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    var title by remember {
        mutableStateOf("")
    }

    var description by remember {
        mutableStateOf("")
    }

    var location by remember {
        mutableStateOf("")
    }

    var category by remember {
        mutableStateOf("Other")
    }

    var type by remember {
        mutableStateOf(initialType)
    }

    var photo by remember {
        mutableStateOf<ByteArray?>(null)
    }

    var preview by remember {
        mutableStateOf<Bitmap?>(null)
    }

    var labels by remember {
        mutableStateOf<List<String>>(emptyList())
    }

    var processingPhoto by remember {
        mutableStateOf(false)
    }

    var publishing by remember {
        mutableStateOf(false)
    }

    var message by remember {
        mutableStateOf("")
    }

    val busy = processingPhoto || publishing

    BackHandler {

        if (!busy) {
            onBack()
        }
    }

    // Recognize objects in the selected image
    fun recognizeImage(bitmap: Bitmap) {

        val labeler = ImageLabeling.getClient(
            ImageLabelerOptions.DEFAULT_OPTIONS
        )

        val inputImage = InputImage.fromBitmap(
            bitmap,
            0
        )

        labeler.process(inputImage)

            .addOnCompleteListener { task ->

                processingPhoto = false

                if (task.isSuccessful) {

                    labels = task.result
                        .sortedByDescending { it.confidence }
                        .take(5)
                        .map { it.text }

                    if (labels.isEmpty()) {

                        message =
                            "No item recognized. Enter details manually."
                    }

                } else {

                    message =
                        "Recognition unavailable. Enter details manually."
                }

                labeler.close()
            }
    }

    // Prepare and compress an image
    fun processPhoto(loader: () -> Bitmap) {

        processingPhoto = true
        message = ""
        labels = emptyList()

        scope.launch {

            try {

                val result = withContext(Dispatchers.IO) {

                    val original = loader()

                    val bytes = ImageUtils.compressImage(
                        original
                    )

                    val bitmap = ImageUtils.decodeImage(
                        bytes
                    )

                    Pair(bytes, bitmap)
                }

                photo = result.first
                preview = result.second

                recognizeImage(result.second)

            } catch (exception: CancellationException) {

                throw exception

            } catch (_: Exception) {

                processingPhoto = false
                message = "Unable to process photograph."
            }
        }
    }

    // Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(

        contract = ActivityResultContracts.PickVisualMedia()

    ) { uri ->

        if (uri != null) {

            processPhoto {

                ImageUtils.loadBitmap(
                    context,
                    uri
                )
            }
        }
    }

    // Capture a photograph using the camera
    val cameraLauncher = rememberLauncherForActivityResult(

        contract = ActivityResultContracts.TakePicturePreview()

    ) { bitmap ->

        if (bitmap != null) {

            processPhoto {
                bitmap
            }
        }
    }

    fun publish() {

        message = ""

        if (title.isBlank()) {

            message = "Please enter an item name."
            return
        }

        if (location.isBlank()) {

            message = "Please enter the item location."
            return
        }

        publishing = true

        val item = Item(

            ownerId = ownerId,

            title = title.trim(),

            description = description.trim(),

            category = category,

            location = location.trim(),

            type = type,

            status = "ACTIVE",

            hasPhoto = photo != null
        )

        repository.publishItem(
            item,
            photo
        ) { success, result ->

            publishing = false

            if (success) {

                onPublished()

            } else {

                message = result
            }
        }
    }

    Column(

        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),

        verticalArrangement = Arrangement.spacedBy(16.dp)

    ) {

        Row(

            verticalAlignment = Alignment.CenterVertically,

            modifier = Modifier.fillMaxWidth()

        ) {

            TextButton(
                onClick = onBack,
                enabled = !busy
            ) {
                Text("‹ Back")
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "NEW REPORT",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Text(
            text = "Report an item",
            style = MaterialTheme.typography.headlineLarge
        )

        Text(
            text = "Help someone recover what matters.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Lost or found selection
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            FilterChip(

                selected = type == "LOST",

                onClick = {
                    type = "LOST"
                },

                enabled = !busy,

                label = {
                    Text("Lost item")
                },

                modifier = Modifier.weight(1f)
            )

            FilterChip(

                selected = type == "FOUND",

                onClick = {
                    type = "FOUND"
                },

                enabled = !busy,

                label = {
                    Text("Found item")
                },

                modifier = Modifier.weight(1f)
            )
        }

        // Photograph section
        Card(

            modifier = Modifier.fillMaxWidth(),

            shape = RoundedCornerShape(24.dp),

            colors = CardDefaults.cardColors(
                containerColor =
                    MaterialTheme.colorScheme.surface
            )

        ) {

            Column(

                modifier = Modifier.padding(16.dp),

                verticalArrangement = Arrangement.spacedBy(12.dp)

            ) {

                Text(
                    text = "Item photograph",
                    style = MaterialTheme.typography.titleLarge
                )

                Box(

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant
                        ),

                    contentAlignment = Alignment.Center

                ) {

                    val currentPreview = preview

                    if (currentPreview != null) {

                        Image(

                            bitmap = currentPreview.asImageBitmap(),

                            contentDescription = "Selected item photograph",

                            contentScale = ContentScale.Fit,

                            modifier = Modifier.fillMaxSize()
                        )

                    } else {

                        Column(

                            horizontalAlignment =
                                Alignment.CenterHorizontally

                        ) {

                            Text(
                                text = "+",
                                fontSize = 40.sp,
                                color =
                                    MaterialTheme.colorScheme.primary
                            )

                            Text("Add an item photograph")

                            Text(
                                text = "Optional",
                                color = MaterialTheme
                                    .colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)
                ) {

                    OutlinedButton(

                        onClick = {

                            try {

                                cameraLauncher.launch(null)

                            } catch (_: Exception) {

                                message =
                                    "Camera application unavailable."
                            }
                        },

                        enabled = !busy,

                        modifier = Modifier.weight(1f)

                    ) {
                        Text("Camera")
                    }

                    OutlinedButton(

                        onClick = {

                            photoPicker.launch(

                                PickVisualMediaRequest(
                                    ActivityResultContracts
                                        .PickVisualMedia.ImageOnly
                                )
                            )
                        },

                        enabled = !busy,

                        modifier = Modifier.weight(1f)

                    ) {
                        Text("Gallery")
                    }
                }

                if (processingPhoto) {

                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Analyzing photograph...")
                }

                if (photo != null && !processingPhoto) {

                    Text(
                        text = "Compressed image • ${
                            photo!!.size / 1024
                        } KB",

                        color =
                            MaterialTheme.colorScheme.primary,

                        fontSize = 12.sp
                    )

                    TextButton(

                        enabled = !busy,

                        onClick = {

                            photo = null
                            preview = null
                            labels = emptyList()
                            message = ""
                        }

                    ) {
                        Text("Remove photo")
                    }
                }
            }
        }

        // ML Kit recognition results
        if (labels.isNotEmpty()) {

            Card(

                modifier = Modifier.fillMaxWidth(),

                shape = RoundedCornerShape(20.dp),

                colors = CardDefaults.cardColors(

                    containerColor =
                        MaterialTheme.colorScheme.primaryContainer
                )

            ) {

                Column(
                    modifier = Modifier.padding(16.dp)
                ) {

                    Text(

                        text = "✦ Visual Item Recognition",

                        fontWeight = FontWeight.Bold,

                        color = MaterialTheme
                            .colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Suggested labels",
                        color = MaterialTheme
                            .colorScheme.onPrimaryContainer
                    )

                    Row(

                        modifier = Modifier.horizontalScroll(
                            rememberScrollState()
                        ),

                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)

                    ) {

                        labels.forEach { label ->

                            SuggestionChip(

                                onClick = {

                                    if (!busy) {
                                        title = label.take(100)
                                    }
                                },

                                label = {
                                    Text(label)
                                }
                            )
                        }
                    }

                    Text(
                        text = "Tap a suggestion to use it as the item name.",
                        fontSize = 12.sp,
                        color = MaterialTheme
                            .colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Item name
        OutlinedTextField(

            value = title,

            onValueChange = {
                title = it.take(100)
            },

            label = {
                Text("Item name")
            },

            placeholder = {
                Text("e.g. Black backpack")
            },

            enabled = !busy,

            singleLine = true,

            shape = RoundedCornerShape(16.dp),

            modifier = Modifier.fillMaxWidth()
        )

        // Item category
        Text(
            text = "Category",
            style = MaterialTheme.typography.titleMedium
        )

        Row(

            modifier = Modifier.horizontalScroll(
                rememberScrollState()
            ),

            horizontalArrangement =
                Arrangement.spacedBy(8.dp)

        ) {

            itemCategories.forEach { option ->

                FilterChip(

                    selected = category == option,

                    enabled = !busy,

                    onClick = {
                        category = option
                    },

                    label = {
                        Text(option)
                    }
                )
            }
        }

        // Manual item location
        OutlinedTextField(

            value = location,

            onValueChange = {
                location = it.take(150)
            },

            label = {
                Text("Location")
            },

            placeholder = {
                Text("e.g. Central Library")
            },

            enabled = !busy,

            singleLine = true,

            shape = RoundedCornerShape(16.dp),

            modifier = Modifier.fillMaxWidth()
        )

        // Item description
        OutlinedTextField(

            value = description,

            onValueChange = {
                description = it.take(1000)
            },

            label = {
                Text("Description")
            },

            placeholder = {
                Text("Describe the item...")
            },

            enabled = !busy,

            minLines = 4,

            shape = RoundedCornerShape(16.dp),

            modifier = Modifier.fillMaxWidth()
        )

        Text(

            text = "Reports are visible to signed-in users. " +
                    "Avoid sharing passwords, ID documents, " +
                    "phone numbers or other sensitive information.",

            fontSize = 12.sp,

            color =
                MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (message.isNotBlank()) {

            Text(
                text = message,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(

            onClick = {
                publish()
            },

            enabled = !busy,

            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),

            shape = RoundedCornerShape(18.dp)

        ) {

            if (publishing) {

                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )

            } else {

                Text(
                    text = "Publish report",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}