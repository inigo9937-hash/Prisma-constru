package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "study_info")
data class StudyInfoEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String,
    val cifSector: String,
    val workCenter: String,
    val evaluatorName: String,
    val evaluatorCredential: String,
    val coeDate: String,
    val minAnonResponses: Int = 3,
)

@Entity(tableName = "cohorts")
data class CohortEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val code: String,
    val name: String,
    val department: String,
    val headcount: Int,
    val shiftPattern: String,
    val rotationLevel: String,
    val description: String,
    val surveyToken: String,
    val createdAt: String,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = CohortEntity::class,
            parentColumns = ["id"],
            childColumns = ["cohortId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("cohortId")],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cohortId: Int,
    val name: String,
    val durationMin: Int,
    val frequencyDesc: String,
    val postureSummary: String,
    val rotationNotes: String,
    val exposureKeysJson: String = "[]",
)

@Entity(
    tableName = "surveys",
    foreignKeys = [
        ForeignKey(
            entity = CohortEntity::class,
            parentColumns = ["id"],
            childColumns = ["cohortId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("cohortId")],
)
data class SurveyEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cohortId: Int,
    val tenure: String,
    val shift: String,
    val dailyHours: Double,
    val effectiveRotation: Boolean,
    val symptomsJson: String,
    val exposuresJson: String,
    val openPainTasks: String = "",
    val openProposals: String = "",
    val submittedAt: String,
)

@Entity(
    tableName = "technical_evals",
    foreignKeys = [
        ForeignKey(
            entity = CohortEntity::class,
            parentColumns = ["id"],
            childColumns = ["cohortId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("cohortId"), Index("taskId")],
)
data class TechnicalEvalEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cohortId: Int,
    val taskId: Int?,
    val taskName: String,
    val method: String,
    val inputsJson: String,
    val resultSummary: String,
    val normalizedCbt: Double,
    val semaphore: String,
    val evaluator: String,
    val evaluatedAt: String,
)

@Entity(
    tableName = "root_causes",
    foreignKeys = [
        ForeignKey(
            entity = CohortEntity::class,
            parentColumns = ["id"],
            childColumns = ["cohortId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("cohortId")],
)
data class RootCauseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cohortId: Int,
    val taskName: String,
    val priorityFactor: String,
    val vector6m: String,
    val whyChain: String,
    val rootCause: String,
    val workshopProposal: String,
    val createdAt: String,
)

@Entity(
    tableName = "action_plans",
    foreignKeys = [
        ForeignKey(
            entity = CohortEntity::class,
            parentColumns = ["id"],
            childColumns = ["cohortId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("cohortId")],
)
data class ActionPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cohortId: Int,
    val causeRef: String,
    val measureTitle: String,
    val stopLevel: String,
    val estimatedReductionPct: Int,
    val viability: String,
    val costEstimate: String,
    val responsible: String,
    val dueDate: String,
    val status: String,
    val icpePre: Double,
    val icpePost: Double? = null,
    val workerValidationPct: Int? = null,
    val noNewRisks: Boolean = true,
    val notes: String = "",
)

@Entity(tableName = "licenses")
data class LicenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orgName: String,
    val planTier: String,
    val licenseKey: String,
    val canaryId: String,
    val maxSeats: Int = 3,
    val expiresYmd: String,
    val isActive: Boolean = true,
    val createdAt: String,
)

@Entity(tableName = "security_events")
data class SecurityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val eventType: String,
    val clientIp: String,
    val detail: String,
    val createdAt: String,
)
