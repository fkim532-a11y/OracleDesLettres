package com.kim.oraclelettres.ui.about

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.BirthRepository
import com.kim.oraclelettres.data.BreastplateRepository
import com.kim.oraclelettres.data.NameRepository
import com.kim.oraclelettres.data.TreeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Les notes et sources des fichiers JSON, reprises telles quelles, et le texte des licences des polices. */
data class AboutTexts(
    val breastplateNote: String,
    val nameNote: String,
    val birthSource: String,
    val birthNote: String,
    val treeSource: String,
    val treeNote: String,
    val fontLicences: String,
    val version: String
)

class AboutViewModel(application: Application) : AndroidViewModel(application) {

    private val _texts = MutableStateFlow<AboutTexts?>(null)
    val texts: StateFlow<AboutTexts?> = _texts.asStateFlow()

    init {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _texts.value = withContext(Dispatchers.IO) {
                val tree = TreeRepository.getTree(app)
                val birth = BirthRepository.get(app)
                fun licence(file: String) = app.assets.open("licences/$file").bufferedReader().use { it.readText() }
                AboutTexts(
                    breastplateNote = BreastplateRepository.get(app).note,
                    nameNote = NameRepository.note(app),
                    birthSource = birth.source,
                    birthNote = birth.note,
                    treeSource = tree.source,
                    treeNote = tree.note,
                    fontLicences = licence("OFL_FrankRuhlLibre.txt") + "\n\n\n" + licence("OFL_CormorantGaramond.txt"),
                    version = runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrNull() ?: ""
                )
            }
        }
    }
}
