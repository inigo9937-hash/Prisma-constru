package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActionPlanEntity
import com.example.data.AppDomainState
import com.example.data.CohortEntity
import com.example.data.LicenseEntity
import com.example.data.PrismaDatabase
import com.example.data.PrismaRepository
import com.example.data.ReportExporter
import com.example.data.StudyInfoEntity
import com.example.domain.CohortUi
import com.example.domain.ErgonomicsEngine
import com.example.domain.OwasSample
import com.example.domain.SecurityEngine
import com.example.domain.TechEvalResult
import com.example.domain.TechMethod
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class AppDestination(val code: String, val title: String) {
    DASHBOARD("01", "Panel de obra"),
    COHORTS("02", "Colectivos y tareas"),
    SURVEYS("03", "Encuestas QR"),
    TECHNICAL("04", "Evaluación técnica"),
    ACTIONS("05", "Plan de mejora"),
    REPORTS("06", "Informes"),
    ADMIN("07", "Administración"),
}

sealed interface AuthMode {
    data object Login : AuthMode
    data object TechnicalPanel : AuthMode
    data class PublicSurvey(
        val cohort: CohortEntity,
        val study: StudyInfoEntity,
        val submitted: Boolean = false,
    ) : AuthMode
}

data class TechPreviewState(
    val taskId: Int,
    val taskName: String,
    val result: TechEvalResult,
    val inputsJson: String,
)

data class PrismaUiState(
    val authMode: AuthMode = AuthMode.Login,
    val hasCustomPassword: Boolean = false,
    val loginError: String? = null,
    val currentTab: AppDestination = AppDestination.DASHBOARD,
    val selectedCohortId: Int? = null,
    val selectedMethod: TechMethod = TechMethod.REBA,
    val techPreview: TechPreviewState? = null,
    val domain: AppDomainState? = null,
) {
    val activeCohort: CohortUi?
        get() {
            val list = domain?.cohorts ?: return null
            return list.firstOrNull { it.entity.id == selectedCohortId } ?: list.firstOrNull()
        }
}

class PrismaViewModel(application: Application) : AndroidViewModel(application) {

    private val db = PrismaDatabase.getInstance(application)
    private val security = SecurityEngine(application)
    private val repository = PrismaRepository(db.prismaDao(), security)

    private val _authMode = MutableStateFlow<AuthMode>(AuthMode.Login)
    private val _hasCustomPassword = MutableStateFlow(false)
    private val _loginError = MutableStateFlow<String?>(null)
    private val _currentTab = MutableStateFlow(AppDestination.DASHBOARD)
    private val _selectedCohortId = MutableStateFlow<Int?>(null)
    private val _selectedMethod = MutableStateFlow(TechMethod.REBA)
    private val _techPreview = MutableStateFlow<TechPreviewState?>(null)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private data class NavPart(
        val authMode: AuthMode,
        val hasCustomPassword: Boolean,
        val loginError: String?,
        val currentTab: AppDestination,
        val selectedCohortId: Int?,
        val selectedMethod: TechMethod,
        val techPreview: TechPreviewState?,
    )

    private val navFlow = combine(
        combine(_authMode, _hasCustomPassword, _loginError) { auth, hasPass, err -> Triple(auth, hasPass, err) },
        combine(_currentTab, _selectedCohortId, _selectedMethod, _techPreview) { tab, cid, m, prev ->
            listOf<Any?>(tab, cid, m, prev)
        },
    ) { (auth, hasPass, err), rest ->
        NavPart(
            authMode = auth,
            hasCustomPassword = hasPass,
            loginError = err,
            currentTab = rest[0] as AppDestination,
            selectedCohortId = rest[1] as Int?,
            selectedMethod = rest[2] as TechMethod,
            techPreview = rest[3] as TechPreviewState?,
        )
    }

    val uiState: StateFlow<PrismaUiState> = combine(
        navFlow,
        repository.stateFlow,
    ) { nav, domain ->
        val resolvedCohortId = nav.selectedCohortId
            ?.takeIf { id -> domain?.cohorts?.any { it.entity.id == id } == true }
            ?: domain?.cohorts?.firstOrNull()?.entity?.id
        PrismaUiState(
            authMode = nav.authMode,
            hasCustomPassword = nav.hasCustomPassword,
            loginError = nav.loginError,
            currentTab = nav.currentTab,
            selectedCohortId = resolvedCohortId,
            selectedMethod = nav.selectedMethod,
            techPreview = nav.techPreview,
            domain = domain,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PrismaUiState(),
    )

    init {
        viewModelScope.launch {
            _hasCustomPassword.value = security.hasCustomPassword()
        }
    }

    private fun toast(msg: String) {
        _messages.tryEmit(msg)
    }

    fun loginDemo() {
        viewModelScope.launch {
            if (_hasCustomPassword.value) {
                _loginError.value = "Introduce tu contraseña técnica configurada."
                return@launch
            }
            val activeLic = uiState.value.domain?.activeLicense
            if (uiState.value.domain != null && activeLic == null) {
                _loginError.value = "No hay una licencia activa y vigente."
                return@launch
            }
            _loginError.value = null
            _authMode.value = AuthMode.TechnicalPanel
        }
    }

    fun loginWithPassword(password: String) {
        viewModelScope.launch {
            if (!_hasCustomPassword.value) {
                _loginError.value = null
                _authMode.value = AuthMode.TechnicalPanel
                return@launch
            }
            if (security.verifyPassword(password)) {
                _loginError.value = null
                _authMode.value = AuthMode.TechnicalPanel
            } else {
                repository.logSecurityEvent("LOGIN_FAILED", "Contraseña administrativa incorrecta")
                _loginError.value = "Contraseña incorrecta"
            }
        }
    }

    fun logout() {
        _techPreview.value = null
        _loginError.value = null
        _authMode.value = AuthMode.Login
    }

    fun openPublicSurveyByToken(token: String) {
        viewModelScope.launch {
            val clean = token.trim().uppercase()
            if (clean.isEmpty()) {
                _loginError.value = "Introduce el código de encuesta QR (ej. PRISMA-EST-01)."
                return@launch
            }
            val cohort = repository.findCohortByToken(clean)
            val study = repository.getStudyOnce()
            if (cohort == null || study == null) {
                _loginError.value = "Código de puesto no encontrado. Verifica el cartel QR de tu obra."
                return@launch
            }
            _loginError.value = null
            _authMode.value = AuthMode.PublicSurvey(cohort = cohort, study = study, submitted = false)
        }
    }

    fun closePublicSurvey() {
        _authMode.value = if (uiState.value.domain != null && _currentTab.value == AppDestination.SURVEYS) {
            AuthMode.Login
        } else {
            AuthMode.Login
        }
    }

    fun returnFromSurveyToPanel() {
        _authMode.value = AuthMode.TechnicalPanel
    }

    fun selectTab(tab: AppDestination) {
        _currentTab.value = tab
        if (tab != AppDestination.TECHNICAL) _techPreview.value = null
    }

    fun selectCohort(cohortId: Int) {
        _selectedCohortId.value = cohortId
        _techPreview.value = null
    }

    fun selectMethod(method: TechMethod) {
        _selectedMethod.value = method
        _techPreview.value = null
    }

    fun createCohort(
        name: String,
        code: String,
        department: String,
        headcount: Int,
        shiftPattern: String,
        rotationLevel: String,
        description: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            runCatching {
                repository.createCohort(name, code, department, headcount, shiftPattern, rotationLevel, description)
            }.onSuccess {
                toast("Colectivo creado")
                onSuccess()
            }.onFailure {
                toast(it.message ?: "Error al crear colectivo")
            }
        }
    }

    fun createTask(
        cohortId: Int,
        name: String,
        durationMin: Int,
        frequencyDesc: String,
        postureSummary: String,
        rotationNotes: String,
        exposureKeys: List<String>,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            runCatching {
                repository.createTask(cohortId, name, durationMin, frequencyDesc, postureSummary, rotationNotes, exposureKeys)
            }.onSuccess {
                toast("Tarea guardada")
                onSuccess()
            }.onFailure {
                toast(it.message ?: "Error al guardar tarea")
            }
        }
    }

    fun updateTaskExposures(taskId: Int, exposureKeys: List<String>) {
        viewModelScope.launch {
            runCatching {
                repository.updateTaskExposures(taskId, exposureKeys)
            }.onSuccess {
                toast("Exposiciones de la tarea actualizadas")
            }.onFailure {
                toast(it.message ?: "Error al actualizar exposiciones")
            }
        }
    }

    fun deleteTask(taskId: Int) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
            toast("Tarea eliminada")
        }
    }

    fun submitPublicSurvey(
        cohortId: Int,
        tenure: String,
        shift: String,
        dailyHours: Double,
        effectiveRotation: Boolean,
        symptoms: Map<String, Triple<Int, Int, Int>>,
        exposures: Map<String, Int>,
        openPainTasks: String,
        openProposals: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.submitPublicSurvey(
                    cohortId, tenure, shift, dailyHours, effectiveRotation,
                    symptoms, exposures, openPainTasks, openProposals,
                )
            }.onSuccess {
                val cur = _authMode.value
                if (cur is AuthMode.PublicSurvey) {
                    _authMode.value = cur.copy(submitted = true)
                }
                toast("Encuesta registrada. Gracias por participar.")
            }.onFailure {
                toast(it.message ?: "Error al enviar encuesta")
            }
        }
    }

    fun previewReba(
        taskId: Int,
        taskName: String,
        trunk: Int,
        neck: Int,
        legs: Int,
        upperArm: Int,
        lowerArm: Int,
        wrist: Int,
        load: Int,
        coupling: Int,
        activity: Int,
    ) {
        runCatching {
            val res = ErgonomicsEngine.calcREBA(trunk, neck, legs, upperArm, lowerArm, wrist, load, coupling, activity)
            val json = JSONObject().apply {
                put("trunk", trunk); put("neck", neck); put("legs", legs)
                put("upper_arm", upperArm); put("lower_arm", lowerArm); put("wrist", wrist)
                put("load", load); put("coupling", coupling); put("activity", activity)
            }.toString()
            _techPreview.value = TechPreviewState(taskId, taskName, res, json)
        }.onFailure { toast(it.message ?: "Error en cálculo REBA") }
    }

    fun previewOwas(
        taskId: Int,
        taskName: String,
        back: Int,
        arms: Int,
        legs: Int,
        load: Int,
        extraSamples: List<OwasSample>,
    ) {
        runCatching {
            val res = ErgonomicsEngine.calcOWAS(back, arms, legs, load, extraSamples)
            val json = repository.buildOwasInputsJson(back, arms, legs, load, extraSamples)
            _techPreview.value = TechPreviewState(taskId, taskName, res, json)
        }.onFailure { toast(it.message ?: "Error en cálculo OWAS") }
    }

    fun previewNiosh(
        taskId: Int,
        taskName: String,
        weight: Double,
        h: Double,
        v: Double,
        d: Double,
        a: Double,
        freq: Double,
        duration: String,
        coupling: String,
        team: String,
    ) {
        runCatching {
            val res = ErgonomicsEngine.calcNIOSH(weight, h, v, d, a, freq, duration, coupling, team)
            val json = JSONObject().apply {
                put("weight", weight); put("lc", 23); put("h", h); put("v", v)
                put("d", d); put("a", a); put("freq", freq)
                put("duration", duration); put("coupling", coupling); put("team", team)
            }.toString()
            _techPreview.value = TechPreviewState(taskId, taskName, res, json)
        }.onFailure { toast(it.message ?: "Datos NIOSH inválidos") }
    }

    fun previewRula(
        taskId: Int,
        taskName: String,
        upperArm: Int,
        lowerArm: Int,
        wrist: Int,
        wristTwist: Int,
        neck: Int,
        trunk: Int,
        legs: Int,
        muscle: Int,
        force: Int,
    ) {
        runCatching {
            val res = ErgonomicsEngine.calcRULA(upperArm, lowerArm, wrist, wristTwist, neck, trunk, legs, muscle, force)
            val json = JSONObject().apply {
                put("upper_arm", upperArm); put("lower_arm", lowerArm); put("wrist", wrist)
                put("wrist_twist", wristTwist); put("neck", neck); put("trunk", trunk)
                put("legs", legs); put("muscle", muscle); put("force", force)
            }.toString()
            _techPreview.value = TechPreviewState(taskId, taskName, res, json)
        }.onFailure { toast(it.message ?: "Error en cálculo RULA") }
    }

    fun previewEpr(
        taskId: Int,
        taskName: String,
        postureKey: String,
        durationIdx: Int,
        microPauses: Boolean,
    ) {
        runCatching {
            val res = ErgonomicsEngine.calcEPR(postureKey, durationIdx, microPauses)
            val json = JSONObject().apply {
                put("posture", postureKey); put("duration_idx", durationIdx); put("micro_pauses", microPauses)
            }.toString()
            _techPreview.value = TechPreviewState(taskId, taskName, res, json)
        }.onFailure { toast(it.message ?: "Error en cálculo EPR") }
    }

    fun saveTechnicalPreview() {
        val preview = _techPreview.value ?: return
        val cohort = uiState.value.activeCohort ?: return
        val evaluator = uiState.value.domain?.study?.evaluatorName ?: "Equipo Técnico PRL"
        viewModelScope.launch {
            runCatching {
                repository.saveTechnicalEvaluation(
                    cohortId = cohort.entity.id,
                    taskId = preview.taskId,
                    result = preview.result,
                    inputsJson = preview.inputsJson,
                    evaluator = evaluator,
                )
            }.onSuccess {
                _techPreview.value = null
                toast("Evaluación guardada")
            }.onFailure {
                toast(it.message ?: "Error al guardar evaluación")
            }
        }
    }

    fun relinkTechnicalEval(evalId: Int, taskId: Int) {
        viewModelScope.launch {
            runCatching { repository.relinkTechnicalEval(evalId, taskId) }
                .onSuccess { toast("Evaluación vinculada a la tarea") }
                .onFailure { toast(it.message ?: "Error al vincular") }
        }
    }

    fun deleteTechnicalEval(evalId: Int) {
        viewModelScope.launch {
            repository.deleteTechnicalEval(evalId)
            toast("Evaluación eliminada")
        }
    }

    fun createRootCause(
        cohortId: Int,
        taskName: String,
        priorityFactor: String,
        vector6m: String,
        whyChain: String,
        rootCause: String,
        workshopProposal: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            runCatching {
                repository.createRootCause(cohortId, taskName, priorityFactor, vector6m, whyChain, rootCause, workshopProposal)
            }.onSuccess {
                toast("Causa raíz registrada")
                onSuccess()
            }.onFailure {
                toast(it.message ?: "Error al registrar causa raíz")
            }
        }
    }

    fun deleteRootCause(id: Int) {
        viewModelScope.launch {
            repository.deleteRootCause(id)
            toast("Causa raíz eliminada")
        }
    }

    fun createActionPlan(
        cohortId: Int,
        measureTitle: String,
        causeRef: String,
        stopLevel: String,
        estimatedReductionPct: Int,
        viability: String,
        costEstimate: String,
        responsible: String,
        dueDate: String,
        icpePre: Double,
        notes: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            runCatching {
                repository.createActionPlan(
                    cohortId, measureTitle, causeRef, stopLevel, estimatedReductionPct,
                    viability, costEstimate, responsible, dueDate, icpePre, notes,
                )
            }.onSuccess {
                toast("Medida creada")
                onSuccess()
            }.onFailure {
                toast(it.message ?: "Error al crear medida")
            }
        }
    }

    fun updateActionPlan(
        existing: ActionPlanEntity,
        status: String,
        icpePost: Double?,
        workerValidationPct: Int?,
        noNewRisks: Boolean,
        notes: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updateActionPlan(existing, status, icpePost, workerValidationPct, noNewRisks, notes)
            }.onSuccess {
                toast("Seguimiento actualizado")
            }.onFailure {
                toast(it.message ?: "Error al actualizar seguimiento")
            }
        }
    }

    fun deleteActionPlan(id: Int) {
        viewModelScope.launch {
            repository.deleteActionPlan(id)
            toast("Medida eliminada")
        }
    }

    fun updateStudyInfo(
        companyName: String,
        cifSector: String,
        workCenter: String,
        evaluatorName: String,
        evaluatorCredential: String,
        minAnonResponses: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updateStudyInfo(companyName, cifSector, workCenter, evaluatorName, evaluatorCredential, minAnonResponses)
            }.onSuccess {
                toast("Datos del estudio guardados")
            }.onFailure {
                toast(it.message ?: "Error al guardar datos")
            }
        }
    }

    fun issueLicense(orgName: String, planTier: String, maxSeats: Int, expiresYmd: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.issueLicense(orgName, planTier, maxSeats, expiresYmd) }
                .onSuccess {
                    toast("Licencia emitida")
                    onSuccess()
                }
                .onFailure { toast(it.message ?: "Error al emitir licencia") }
        }
    }

    fun toggleLicense(license: LicenseEntity) {
        viewModelScope.launch {
            repository.toggleLicense(license)
            toast("Estado de licencia actualizado")
        }
    }

    fun setCustomPassword(password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                security.setCustomPassword(password)
                _hasCustomPassword.value = true
                repository.logSecurityEvent("PASSWORD_UPDATED", "Contraseña de acceso técnico configurada.")
            }.onSuccess {
                toast("Contraseña técnica actualizada")
                onSuccess()
            }.onFailure {
                toast(it.message ?: "Error al configurar contraseña")
            }
        }
    }

    fun clearCustomPassword() {
        viewModelScope.launch {
            security.clearCustomPassword()
            _hasCustomPassword.value = false
            repository.logSecurityEvent("DEMO_ACCESS_RESTORED", "Acceso rápido de demostración habilitado.")
            toast("Modo acceso rápido restaurado")
        }
    }

    fun exportPdfReport(context: Context) {
        val study = uiState.value.domain?.study ?: return
        val cohort = uiState.value.activeCohort ?: return
        runCatching {
            ReportExporter.exportAndSharePdf(context, study, cohort)
        }.onFailure {
            toast("No se pudo generar el PDF: ${it.message}")
        }
    }

    fun exportJsonReport(context: Context) {
        val study = uiState.value.domain?.study ?: return
        val cohort = uiState.value.activeCohort ?: return
        runCatching {
            ReportExporter.exportAndShareJson(context, study, cohort)
        }.onFailure {
            toast("No se pudo exportar el JSON: ${it.message}")
        }
    }
}
