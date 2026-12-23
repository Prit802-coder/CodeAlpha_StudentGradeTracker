package com.codealpha.smartgrade.repository;

import com.codealpha.smartgrade.domain.AcademicData;

/**
 * Stores and retrieves a complete SmartGrade data snapshot.
 */
public interface DataRepository {
    /**
     * Loads every supported record file without changing stored data.
     *
     * @return loaded snapshot, or an empty snapshot when the folder has no data
     * @throws DataAccessException when data cannot be read safely
     */
    AcademicData load();

    /**
     * Saves a complete snapshot using the repository's safe-save policy.
     *
     * @param data records to persist
     * @throws DataAccessException when data cannot be saved safely
     */
    void save(AcademicData data);
}
