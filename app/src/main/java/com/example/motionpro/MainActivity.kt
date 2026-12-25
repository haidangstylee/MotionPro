package com.example.motionpro

import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.divider.MaterialDivider
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

class MainActivity : AppCompatActivity() {

    private lateinit var repo: QuoteRepository

    // Quote card views
    private lateinit var tvCategoryBadge: TextView
    private lateinit var tvQuoteText: TextView
    private lateinit var tvQuoteAuthor: TextView
    private lateinit var btnNextQuote: MaterialButton
    private lateinit var btnCopyQuote: MaterialButton
    private lateinit var btnFavorite: MaterialButton

    // Collections & custom quote views
    private lateinit var btnViewFavorites: MaterialButton
    private lateinit var btnManageCustom: MaterialButton
    private lateinit var etCustomQuote: TextInputEditText
    private lateinit var etCustomAuthor: TextInputEditText
    private lateinit var btnAddCustomQuote: MaterialButton

    // Category filter chips
    private lateinit var categoryChips: Map<String, Chip>

    // Widget preview views
    private lateinit var widgetPreviewContainer: FrameLayout
    private lateinit var ivPreviewBg: ImageView
    private lateinit var vPreviewOverlay: View
    private lateinit var ivPreviewThumb: ImageView
    private lateinit var tvPreviewQuote: TextView
    private lateinit var tvPreviewAuthor: TextView

    // Widget settings views
    private lateinit var switchPinned: MaterialSwitch
    private lateinit var etPinnedText: TextInputEditText
    private lateinit var btnSavePinned: MaterialButton
    private lateinit var btnPickImage: MaterialButton
    private lateinit var btnRemoveImage: MaterialButton
    private lateinit var tvImageStatus: TextView
    private lateinit var rgImageMode: RadioGroup
    private lateinit var layoutOverlayControl: LinearLayout
    private lateinit var tvOverlayValue: TextView
    private lateinit var seekBarOverlay: SeekBar

    private var currentQuote: Quote? = null
    private var previewBitmap: Bitmap? = null
    private var isUpdatingUi = false

    private val categoryLabels = mapOf(
        "ca_dao" to "Ca dao tục ngữ",
        "ky_luat" to "Kỷ luật",
        "khac_ky" to "Khắc kỷ",
        "hoc_tap" to "Học tập",
        "ban_linh" to "Bản lĩnh",
        "custom" to "Câu tự thêm"
    )

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            savePickedImage(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val scrollView = findViewById<ScrollView>(R.id.mainScrollView)
        ViewCompat.setOnApplyWindowInsetsListener(scrollView) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        repo = QuoteRepository(this)
        bindViews()
        setupListeners()
        loadInitialState()

        // Lập lịch tự động đổi câu mỗi 1 giờ
        QuoteWidgetWorker.schedule(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        previewBitmap?.recycle()
        previewBitmap = null
    }

    private fun bindViews() {
        tvCategoryBadge = findViewById(R.id.tvCategoryBadge)
        tvQuoteText = findViewById(R.id.tvQuoteText)
        tvQuoteAuthor = findViewById(R.id.tvQuoteAuthor)
        btnNextQuote = findViewById(R.id.btnNextQuote)
        btnCopyQuote = findViewById(R.id.btnCopyQuote)
        btnFavorite = findViewById(R.id.btnFavorite)

        btnViewFavorites = findViewById(R.id.btnViewFavorites)
        btnManageCustom = findViewById(R.id.btnManageCustom)
        etCustomQuote = findViewById(R.id.etCustomQuote)
        etCustomAuthor = findViewById(R.id.etCustomAuthor)
        btnAddCustomQuote = findViewById(R.id.btnAddCustomQuote)

        categoryChips = mapOf(
            "ca_dao" to findViewById(R.id.chipCaDao),
            "ky_luat" to findViewById(R.id.chipKyLuat),
            "khac_ky" to findViewById(R.id.chipKhacKy),
            "hoc_tap" to findViewById(R.id.chipHocTap),
            "ban_linh" to findViewById(R.id.chipBanLinh),
            "custom" to findViewById(R.id.chipCustom)
        )

        widgetPreviewContainer = findViewById(R.id.widgetPreviewContainer)
        widgetPreviewContainer.clipToOutline = true
        ivPreviewBg = findViewById(R.id.ivPreviewBg)
        vPreviewOverlay = findViewById(R.id.vPreviewOverlay)
        ivPreviewThumb = findViewById(R.id.ivPreviewThumb)
        tvPreviewQuote = findViewById(R.id.tvPreviewQuote)
        tvPreviewAuthor = findViewById(R.id.tvPreviewAuthor)

        switchPinned = findViewById(R.id.switchPinned)
        etPinnedText = findViewById(R.id.etPinnedText)
        btnSavePinned = findViewById(R.id.btnSavePinned)
        btnPickImage = findViewById(R.id.btnPickImage)
        btnRemoveImage = findViewById(R.id.btnRemoveImage)
        tvImageStatus = findViewById(R.id.tvImageStatus)
        rgImageMode = findViewById(R.id.rgImageMode)
        layoutOverlayControl = findViewById(R.id.layoutOverlayControl)
        tvOverlayValue = findViewById(R.id.tvOverlayValue)
        seekBarOverlay = findViewById(R.id.seekBarOverlay)
    }

    private fun setupListeners() {
        // 1. Thẻ câu nói hôm nay
        btnNextQuote.setOnClickListener {
            val next = repo.pickNextRandomQuote()
            displayQuote(next)
            QuoteWidgetProvider.updateAllWidgets(this)
        }

        btnCopyQuote.setOnClickListener {
            currentQuote?.let { copyQuoteToClipboard(it) }
        }

        btnFavorite.setOnClickListener {
            val quote = currentQuote ?: return@setOnClickListener
            val added = repo.toggleFavorite(quote.id)
            updateFavoriteButton(added)
            updateCounts()
            val msg = if (added) "Đã thêm vào yêu thích" else "Đã bỏ yêu thích"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        // 2. Danh sách Yêu thích & Câu tự thêm
        btnViewFavorites.setOnClickListener {
            showFavoritesDialog()
        }

        btnManageCustom.setOnClickListener {
            showCustomQuotesDialog()
        }

        btnAddCustomQuote.setOnClickListener {
            val text = etCustomQuote.text?.toString()?.trim().orEmpty()
            val author = etCustomAuthor.text?.toString()?.trim().orEmpty()
            if (text.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập nội dung câu nói", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            repo.addCustomQuote(text, author)
            etCustomQuote.setText("")
            etCustomAuthor.setText("")
            updateCounts()
            QuoteWidgetProvider.updateAllWidgets(this)
            Toast.makeText(this, "Đã thêm câu nói mới", Toast.LENGTH_SHORT).show()
        }

        // 3. Bộ lọc chủ đề
        categoryChips.forEach { (categoryKey, chip) ->
            chip.setOnCheckedChangeListener { _, isChecked ->
                if (isUpdatingUi) return@setOnCheckedChangeListener
                val updated = repo.getEnabledCategories().toMutableSet()
                if (isChecked) {
                    updated.add(categoryKey)
                } else {
                    if (updated.size <= 1) {
                        isUpdatingUi = true
                        chip.isChecked = true
                        isUpdatingUi = false
                        Toast.makeText(
                            this,
                            "Cần bật ít nhất 1 chủ đề",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnCheckedChangeListener
                    }
                    updated.remove(categoryKey)
                }
                repo.setEnabledCategories(updated)
                displayQuote(repo.getCurrentQuote())
                QuoteWidgetProvider.updateAllWidgets(this)
            }
        }

        // 4. Cài đặt Widget cá nhân: Ghim chữ
        switchPinned.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingUi) return@setOnCheckedChangeListener
            val pinnedText = etPinnedText.text?.toString()?.trim().orEmpty()
            repo.setPinnedConfig(isChecked, pinnedText)
            if (isChecked && pinnedText.isEmpty()) {
                Toast.makeText(
                    this,
                    "Hãy nhập câu muốn ghim rồi bấm Lưu chữ ghim",
                    Toast.LENGTH_SHORT
                ).show()
            }
            updateWidgetPreview()
            QuoteWidgetProvider.updateAllWidgets(this)
        }

        btnSavePinned.setOnClickListener {
            val pinnedText = etPinnedText.text?.toString()?.trim().orEmpty()
            val isPinned = switchPinned.isChecked
            if (isPinned && pinnedText.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập nội dung muốn ghim", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            repo.setPinnedConfig(isPinned, pinnedText)
            updateWidgetPreview()
            QuoteWidgetProvider.updateAllWidgets(this)
            Toast.makeText(this, "Đã lưu chữ ghim lên Widget", Toast.LENGTH_SHORT).show()
        }

        // 5. Ảnh cá nhân & chế độ ảnh
        btnPickImage.setOnClickListener {
            pickImageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        btnRemoveImage.setOnClickListener {
            val oldPath = repo.getWidgetImagePath()
            if (!oldPath.isNullOrEmpty()) {
                val oldFile = File(oldPath)
                if (oldFile.exists()) {
                    oldFile.delete()
                }
            }
            repo.setWidgetImageConfig(null, "none", seekBarOverlay.progress)
            syncWidgetImageUi()
            QuoteWidgetProvider.updateAllWidgets(this)
            Toast.makeText(this, "Đã xóa ảnh Widget", Toast.LENGTH_SHORT).show()
        }

        rgImageMode.setOnCheckedChangeListener { _, checkedId ->
            if (isUpdatingUi) return@setOnCheckedChangeListener
            val mode = when (checkedId) {
                R.id.rbModeBackground -> "background"
                R.id.rbModeThumbnail -> "thumbnail"
                else -> "none"
            }
            val currentPath = repo.getWidgetImagePath()
            repo.setWidgetImageConfig(currentPath, mode, seekBarOverlay.progress)
            layoutOverlayControl.visibility =
                if (mode == "background") View.VISIBLE else View.GONE
            if (mode != "none" && !hasValidWidgetImage()) {
                Toast.makeText(
                    this,
                    "Hãy chọn một ảnh để hiển thị trên Widget",
                    Toast.LENGTH_SHORT
                ).show()
            }
            updateWidgetPreview()
            QuoteWidgetProvider.updateAllWidgets(this)
        }

        seekBarOverlay.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val clamped = progress.coerceIn(0, 220)
                tvOverlayValue.text = "Độ tối lớp phủ: $clamped / 220"
                if (repo.getWidgetImageMode() == "background" && hasValidWidgetImage()) {
                    vPreviewOverlay.setBackgroundColor(Color.argb(clamped, 0, 0, 0))
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                val alpha = (seekBar?.progress ?: repo.getWidgetOverlayAlpha()).coerceIn(0, 220)
                repo.setWidgetImageConfig(
                    repo.getWidgetImagePath(),
                    repo.getWidgetImageMode(),
                    alpha
                )
                updateWidgetPreview()
                QuoteWidgetProvider.updateAllWidgets(this@MainActivity)
            }
        })
    }

    private fun loadInitialState() {
        isUpdatingUi = true
        val enabled = repo.getEnabledCategories()
        categoryChips.forEach { (key, chip) ->
            chip.isChecked = key in enabled
        }

        switchPinned.isChecked = repo.isPinnedMode()
        etPinnedText.setText(repo.getPinnedText())
        isUpdatingUi = false

        displayQuote(repo.getCurrentQuote())
        updateCounts()
        syncWidgetImageUi()
    }

    private fun displayQuote(quote: Quote) {
        currentQuote = quote
        tvCategoryBadge.text = categoryLabels[quote.category] ?: quote.category
        tvQuoteText.text = quote.text
        tvQuoteAuthor.text = if (quote.author.isNotEmpty()) "— ${quote.author}" else ""
        tvQuoteAuthor.visibility = if (quote.author.isNotEmpty()) View.VISIBLE else View.GONE
        updateFavoriteButton(repo.isFavorite(quote.id))
        updateWidgetPreview()
    }

    private fun updateFavoriteButton(isFav: Boolean) {
        val iconRes = if (isFav) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border
        btnFavorite.setIconResource(iconRes)
        val tintColor = if (isFav) {
            resolveThemeColor(androidx.appcompat.R.attr.colorError)
        } else {
            resolveThemeColor(com.google.android.material.R.attr.colorOnSecondaryContainer)
        }
        btnFavorite.iconTint = ColorStateList.valueOf(tintColor)
    }

    private fun updateCounts() {
        val favCount = repo.getFavoriteQuotes().size
        val customCount = repo.getCustomQuotes().size
        btnViewFavorites.text = "Yêu thích ($favCount)"
        btnManageCustom.text = "Câu tự thêm ($customCount)"
    }

    private fun syncWidgetImageUi() {
        isUpdatingUi = true
        val mode = repo.getWidgetImageMode()
        val radioId = when (mode) {
            "background" -> R.id.rbModeBackground
            "thumbnail" -> R.id.rbModeThumbnail
            else -> R.id.rbModeNone
        }
        rgImageMode.check(radioId)

        val alpha = repo.getWidgetOverlayAlpha().coerceIn(0, 220)
        seekBarOverlay.progress = alpha
        tvOverlayValue.text = "Độ tối lớp phủ: $alpha / 220"
        layoutOverlayControl.visibility = if (mode == "background") View.VISIBLE else View.GONE
        isUpdatingUi = false

        val hasImage = hasValidWidgetImage()
        btnRemoveImage.isEnabled = hasImage
        tvImageStatus.text = if (hasImage) {
            "Đã lưu ảnh riêng (đã nén nhẹ cho Widget)"
        } else {
            "Chưa chọn ảnh"
        }

        reloadPreviewBitmap()
        updateWidgetPreview()
    }

    private fun hasValidWidgetImage(): Boolean {
        val path = repo.getWidgetImagePath()
        return !path.isNullOrEmpty() && File(path).exists()
    }

    private fun reloadPreviewBitmap() {
        previewBitmap?.recycle()
        previewBitmap = null
        val path = repo.getWidgetImagePath()
        if (!path.isNullOrEmpty()) {
            val file = File(path)
            if (file.exists()) {
                previewBitmap = BitmapFactory.decodeFile(file.absolutePath)
            }
        }
    }

    private fun updateWidgetPreview() {
        if (repo.isPinnedMode() && repo.getPinnedText().isNotEmpty()) {
            tvPreviewQuote.text = repo.getPinnedText()
            tvPreviewAuthor.text = "— Đã ghim"
            tvPreviewAuthor.visibility = View.VISIBLE
        } else {
            val quote = currentQuote ?: repo.getCurrentQuote()
            tvPreviewQuote.text = quote.text
            tvPreviewAuthor.text = if (quote.author.isNotEmpty()) "— ${quote.author}" else ""
            tvPreviewAuthor.visibility = if (quote.author.isNotEmpty()) View.VISIBLE else View.GONE
        }

        ivPreviewBg.visibility = View.GONE
        vPreviewOverlay.visibility = View.GONE
        ivPreviewThumb.visibility = View.GONE

        val bitmap = previewBitmap
        if (bitmap != null && !bitmap.isRecycled) {
            when (repo.getWidgetImageMode()) {
                "background" -> {
                    ivPreviewBg.setImageBitmap(bitmap)
                    ivPreviewBg.visibility = View.VISIBLE
                    val alpha = repo.getWidgetOverlayAlpha().coerceIn(0, 220)
                    vPreviewOverlay.setBackgroundColor(Color.argb(alpha, 0, 0, 0))
                    vPreviewOverlay.visibility = View.VISIBLE
                }

                "thumbnail" -> {
                    ivPreviewThumb.setImageBitmap(bitmap)
                    ivPreviewThumb.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun copyQuoteToClipboard(quote: Quote) {
        val content = if (quote.author.isNotEmpty()) {
            "\"${quote.text}\" — ${quote.author}"
        } else {
            quote.text
        }
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Quote", content))
        Toast.makeText(this, "Đã sao chép câu nói", Toast.LENGTH_SHORT).show()
    }

    private fun showFavoritesDialog() {
        val favorites = repo.getFavoriteQuotes()
        if (favorites.isEmpty()) {
            MaterialAlertDialogBuilder(this)
                .setTitle("Câu yêu thích")
                .setMessage("Bạn chưa thả tim câu nào.")
                .setPositiveButton("Đóng", null)
                .show()
            return
        }
        showQuoteListDialog(
            title = "Câu yêu thích (${favorites.size})",
            quotes = favorites,
            deleteDescription = "Bỏ yêu thích",
            onDelete = { quote ->
                repo.toggleFavorite(quote.id)
                if (currentQuote?.id == quote.id) {
                    updateFavoriteButton(false)
                }
                updateCounts()
            }
        )
    }

    private fun showCustomQuotesDialog() {
        val customQuotes = repo.getCustomQuotes()
        if (customQuotes.isEmpty()) {
            MaterialAlertDialogBuilder(this)
                .setTitle("Câu tự thêm")
                .setMessage("Chưa có câu tự thêm nào. Bạn có thể thêm ở ô nhập ngay bên dưới.")
                .setPositiveButton("Đóng", null)
                .show()
            return
        }
        showQuoteListDialog(
            title = "Câu tự thêm (${customQuotes.size})",
            quotes = customQuotes,
            deleteDescription = "Xóa câu",
            onDelete = { quote ->
                repo.deleteCustomQuote(quote.id)
                updateCounts()
                displayQuote(repo.getCurrentQuote())
                QuoteWidgetProvider.updateAllWidgets(this)
            }
        )
    }

    private fun showQuoteListDialog(
        title: String,
        quotes: List<Quote>,
        deleteDescription: String,
        onDelete: (Quote) -> Unit
    ) {
        val scrollView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padTop = dpToPx(8)
            setPadding(0, padTop, 0, padTop)
        }
        scrollView.addView(container)

        val inflater = LayoutInflater.from(this)
        var dialogRef: AlertDialog? = null

        fun populate(items: List<Quote>) {
            container.removeAllViews()
            if (items.isEmpty()) {
                val emptyText = TextView(this).apply {
                    text = "Danh sách trống."
                    setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(16))
                    setTextColor(resolveThemeColor(com.google.android.material.R.attr.colorOnSurfaceVariant))
                }
                container.addView(emptyText)
                return
            }

            items.forEachIndexed { index, quote ->
                val itemView = inflater.inflate(R.layout.dialog_quote_item, container, false)
                val tvText = itemView.findViewById<TextView>(R.id.tvDialogQuoteText)
                val tvAuthor = itemView.findViewById<TextView>(R.id.tvDialogQuoteAuthor)
                val btnCopy = itemView.findViewById<MaterialButton>(R.id.btnDialogActionCopy)
                val btnDelete = itemView.findViewById<MaterialButton>(R.id.btnDialogActionDelete)

                tvText.text = quote.text
                tvAuthor.text = if (quote.author.isNotEmpty()) "— ${quote.author}" else ""
                tvAuthor.visibility = if (quote.author.isNotEmpty()) View.VISIBLE else View.GONE

                btnCopy.setOnClickListener {
                    copyQuoteToClipboard(quote)
                }

                btnDelete.contentDescription = deleteDescription
                btnDelete.setOnClickListener {
                    onDelete(quote)
                    val remaining = items.filter { it.id != quote.id }
                    populate(remaining)
                    if (remaining.isEmpty()) {
                        dialogRef?.dismiss()
                    }
                }

                container.addView(itemView)
                if (index < items.lastIndex) {
                    val divider = MaterialDivider(this).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            marginStart = dpToPx(16)
                            marginEnd = dpToPx(16)
                        }
                    }
                    container.addView(divider)
                }
            }
        }

        populate(quotes)

        dialogRef = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setView(scrollView)
            .setPositiveButton("Đóng", null)
            .create()
        dialogRef.show()
    }

    private fun savePickedImage(uri: Uri) {
        btnPickImage.isEnabled = false
        tvImageStatus.text = "Đang tối ưu ảnh cho Widget..."

        lifecycleScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                compressAndSaveImage(uri)
            }
            btnPickImage.isEnabled = true

            if (savedPath != null) {
                val currentMode = repo.getWidgetImageMode()
                val newMode = if (currentMode == "none") "background" else currentMode
                repo.setWidgetImageConfig(savedPath, newMode, seekBarOverlay.progress)
                syncWidgetImageUi()
                QuoteWidgetProvider.updateAllWidgets(this@MainActivity)
                Toast.makeText(
                    this@MainActivity,
                    "Đã cập nhật ảnh Widget",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                syncWidgetImageUi()
                Toast.makeText(
                    this@MainActivity,
                    "Không thể đọc ảnh đã chọn",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * Giải mã ảnh theo kích thước nhỏ (tối đa 720px), xoay đúng hướng EXIF
     * và nén JPEG nhẹ vào filesDir để tránh tràn bộ nhớ RemoteViews trên Widget.
     */
    private fun compressAndSaveImage(uri: Uri): String? {
        return try {
            val maxSize = 720

            // 1. Đọc kích thước gốc
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return null
            }

            // 2. Tính hệ số thu nhỏ an toàn
            var sampleSize = 1
            while (
                boundsOptions.outWidth / sampleSize > maxSize * 2 ||
                boundsOptions.outHeight / sampleSize > maxSize * 2
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            var bitmap = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            // 3. Xoay ảnh theo EXIF (nếu có)
            val rotation = readExifRotation(uri)
            if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
                )
                if (rotated != bitmap) {
                    bitmap.recycle()
                    bitmap = rotated
                }
            }

            // 4. Resize cạnh dài về tối đa 720px
            val longest = max(bitmap.width, bitmap.height)
            if (longest > maxSize) {
                val ratio = maxSize.toFloat() / longest.toFloat()
                val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
                if (scaled != bitmap) {
                    bitmap.recycle()
                    bitmap = scaled
                }
            }

            // 5. Nén JPEG vào filesDir
            val outputFile = File(filesDir, "widget_image.jpg")
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            bitmap.recycle()
            outputFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun readExifRotation(uri: Uri): Float {
        return try {
            contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (
                    exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun resolveThemeColor(attrRes: Int): Int {
        val typedValue = TypedValue()
        return if (theme.resolveAttribute(attrRes, typedValue, true)) {
            if (typedValue.resourceId != 0) {
                ContextCompat.getColor(this, typedValue.resourceId)
            } else {
                typedValue.data
            }
        } else {
            Color.BLACK
        }
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
