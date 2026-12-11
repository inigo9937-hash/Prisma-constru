package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PrismaDao {
    @Query("SELECT * FROM study_info WHERE id = 1")
    fun observeStudyInfo(): Flow<StudyInfoEntity?>

    @Query("SELECT * FROM study_info WHERE id = 1")
    suspend fun getStudyInfoOnce(): StudyInfoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyInfo(study: StudyInfoEntity)

    @Query("SELECT * FROM cohorts ORDER BY id ASC")
    fun observeCohorts(): Flow<List<CohortEntity>>

    @Query("SELECT * FROM cohorts WHERE UPPER(surveyToken) = UPPER(:token) LIMIT 1")
    suspend fun findCohortByToken(token: String): CohortEntity?

    @Query("SELECT COUNT(*) FROM cohorts")
    suspend fun countCohorts(): Int

    @Insert
    suspend fun insertCohort(cohort: CohortEntity): Long

    @Query("DELETE FROM cohorts WHERE id = :id")
    suspend fun deleteCohortById(id: Int)

    @Query("SELECT * FROM tasks ORDER BY id ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Insert
    suspend fun insertTask(task: TaskEntity): Long

    @Insert
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Int): TaskEntity?

    @Query("UPDATE tasks SET exposureKeysJson = :exposureKeysJson WHERE id = :taskId")
    suspend fun updateTaskExposures(taskId: Int, exposureKeysJson: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Int)

    @Query("SELECT * FROM surveys ORDER BY id ASC")
    fun observeSurveys(): Flow<List<SurveyEntity>>

    @Insert
    suspend fun insertSurvey(survey: SurveyEntity): Long

    @Insert
    suspend fun insertSurveys(surveys: List<SurveyEntity>)

    @Query("SELECT * FROM technical_evals ORDER BY id DESC")
    fun observeTechnicalEvals(): Flow<List<TechnicalEvalEntity>>

    @Insert
    suspend fun insertTechnicalEval(eval: TechnicalEvalEntity): Long

    @Insert
    suspend fun insertTechnicalEvals(evals: List<TechnicalEvalEntity>)

    @Query("UPDATE technical_evals SET taskId = :taskId, taskName = :taskName WHERE id = :evalId")
    suspend fun relinkTechnicalEval(evalId: Int, taskId: Int, taskName: String)

    @Query("DELETE FROM technical_evals WHERE id = :id")
    suspend fun deleteTechnicalEvalById(id: Int)

    @Query("SELECT * FROM root_causes ORDER BY id DESC")
    fun observeRootCauses(): Flow<List<RootCauseEntity>>

    @Insert
    suspend fun insertRootCause(cause: RootCauseEntity): Long

    @Insert
    suspend fun insertRootCauses(causes: List<RootCauseEntity>)

    @Query("DELETE FROM root_causes WHERE id = :id")
    suspend fun deleteRootCauseById(id: Int)

    @Query("SELECT * FROM action_plans ORDER BY id DESC")
    fun observeActionPlans(): Flow<List<ActionPlanEntity>>

    @Insert
    suspend fun insertActionPlan(plan: ActionPlanEntity): Long

    @Insert
    suspend fun insertActionPlans(plans: List<ActionPlanEntity>)

    @Update
    suspend fun updateActionPlan(plan: ActionPlanEntity)

    @Query("DELETE FROM action_plans WHERE id = :id")
    suspend fun deleteActionPlanById(id: Int)

    @Query("SELECT * FROM licenses ORDER BY id ASC")
    fun observeLicenses(): Flow<List<LicenseEntity>>

    @Insert
    suspend fun insertLicense(license: LicenseEntity): Long

    @Query("UPDATE licenses SET isActive = :isActive WHERE id = :id")
    suspend fun setLicenseActive(id: Int, isActive: Boolean)

    @Query("SELECT * FROM security_events ORDER BY id DESC LIMIT 60")
    fun observeSecurityEvents(): Flow<List<SecurityEventEntity>>

    @Insert
    suspend fun insertSecurityEvent(event: SecurityEventEntity): Long

    @Insert
    suspend fun insertSecurityEvents(events: List<SecurityEventEntity>)
}
