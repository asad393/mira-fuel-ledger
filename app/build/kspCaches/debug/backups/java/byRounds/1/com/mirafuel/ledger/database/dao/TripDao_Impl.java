package com.mirafuel.ledger.database.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.mirafuel.ledger.database.MiraConverters;
import com.mirafuel.ledger.database.entity.ConfidenceLevel;
import com.mirafuel.ledger.database.entity.FuelCalculationMethod;
import com.mirafuel.ledger.database.entity.TripCategory;
import com.mirafuel.ledger.database.entity.TripEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class TripDao_Impl implements TripDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<TripEntity> __insertionAdapterOfTripEntity;

  private final MiraConverters __miraConverters = new MiraConverters();

  private final EntityDeletionOrUpdateAdapter<TripEntity> __updateAdapterOfTripEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteById;

  public TripDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfTripEntity = new EntityInsertionAdapter<TripEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `trips` (`id`,`vehicleId`,`startTimestampMs`,`endTimestampMs`,`category`,`classificationConfirmed`,`distanceKm`,`durationSeconds`,`ecoIdleStoppedSeconds`,`stationaryIdleSeconds`,`estimatedFuelLitres`,`calculationMethod`,`fuelPricePerLitre`,`fuelExpensePkr`,`confidenceLevel`,`calibrationVersion`,`isCompleted`,`hasIncompleteData`,`incompleteReason`,`manualCorrectionNote`,`correctedAtMs`,`parentMergedFromIds`,`notes`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TripEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getVehicleId());
        statement.bindLong(3, entity.getStartTimestampMs());
        if (entity.getEndTimestampMs() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getEndTimestampMs());
        }
        final String _tmp = __miraConverters.fromTripCategory(entity.getCategory());
        statement.bindString(5, _tmp);
        final int _tmp_1 = entity.getClassificationConfirmed() ? 1 : 0;
        statement.bindLong(6, _tmp_1);
        statement.bindDouble(7, entity.getDistanceKm());
        statement.bindLong(8, entity.getDurationSeconds());
        statement.bindLong(9, entity.getEcoIdleStoppedSeconds());
        statement.bindLong(10, entity.getStationaryIdleSeconds());
        statement.bindDouble(11, entity.getEstimatedFuelLitres());
        final String _tmp_2 = __miraConverters.fromCalcMethod(entity.getCalculationMethod());
        statement.bindString(12, _tmp_2);
        statement.bindDouble(13, entity.getFuelPricePerLitre());
        statement.bindDouble(14, entity.getFuelExpensePkr());
        final String _tmp_3 = __miraConverters.fromConfidence(entity.getConfidenceLevel());
        statement.bindString(15, _tmp_3);
        statement.bindLong(16, entity.getCalibrationVersion());
        final int _tmp_4 = entity.isCompleted() ? 1 : 0;
        statement.bindLong(17, _tmp_4);
        final int _tmp_5 = entity.getHasIncompleteData() ? 1 : 0;
        statement.bindLong(18, _tmp_5);
        if (entity.getIncompleteReason() == null) {
          statement.bindNull(19);
        } else {
          statement.bindString(19, entity.getIncompleteReason());
        }
        if (entity.getManualCorrectionNote() == null) {
          statement.bindNull(20);
        } else {
          statement.bindString(20, entity.getManualCorrectionNote());
        }
        if (entity.getCorrectedAtMs() == null) {
          statement.bindNull(21);
        } else {
          statement.bindLong(21, entity.getCorrectedAtMs());
        }
        if (entity.getParentMergedFromIds() == null) {
          statement.bindNull(22);
        } else {
          statement.bindString(22, entity.getParentMergedFromIds());
        }
        if (entity.getNotes() == null) {
          statement.bindNull(23);
        } else {
          statement.bindString(23, entity.getNotes());
        }
      }
    };
    this.__updateAdapterOfTripEntity = new EntityDeletionOrUpdateAdapter<TripEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `trips` SET `id` = ?,`vehicleId` = ?,`startTimestampMs` = ?,`endTimestampMs` = ?,`category` = ?,`classificationConfirmed` = ?,`distanceKm` = ?,`durationSeconds` = ?,`ecoIdleStoppedSeconds` = ?,`stationaryIdleSeconds` = ?,`estimatedFuelLitres` = ?,`calculationMethod` = ?,`fuelPricePerLitre` = ?,`fuelExpensePkr` = ?,`confidenceLevel` = ?,`calibrationVersion` = ?,`isCompleted` = ?,`hasIncompleteData` = ?,`incompleteReason` = ?,`manualCorrectionNote` = ?,`correctedAtMs` = ?,`parentMergedFromIds` = ?,`notes` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TripEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getVehicleId());
        statement.bindLong(3, entity.getStartTimestampMs());
        if (entity.getEndTimestampMs() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getEndTimestampMs());
        }
        final String _tmp = __miraConverters.fromTripCategory(entity.getCategory());
        statement.bindString(5, _tmp);
        final int _tmp_1 = entity.getClassificationConfirmed() ? 1 : 0;
        statement.bindLong(6, _tmp_1);
        statement.bindDouble(7, entity.getDistanceKm());
        statement.bindLong(8, entity.getDurationSeconds());
        statement.bindLong(9, entity.getEcoIdleStoppedSeconds());
        statement.bindLong(10, entity.getStationaryIdleSeconds());
        statement.bindDouble(11, entity.getEstimatedFuelLitres());
        final String _tmp_2 = __miraConverters.fromCalcMethod(entity.getCalculationMethod());
        statement.bindString(12, _tmp_2);
        statement.bindDouble(13, entity.getFuelPricePerLitre());
        statement.bindDouble(14, entity.getFuelExpensePkr());
        final String _tmp_3 = __miraConverters.fromConfidence(entity.getConfidenceLevel());
        statement.bindString(15, _tmp_3);
        statement.bindLong(16, entity.getCalibrationVersion());
        final int _tmp_4 = entity.isCompleted() ? 1 : 0;
        statement.bindLong(17, _tmp_4);
        final int _tmp_5 = entity.getHasIncompleteData() ? 1 : 0;
        statement.bindLong(18, _tmp_5);
        if (entity.getIncompleteReason() == null) {
          statement.bindNull(19);
        } else {
          statement.bindString(19, entity.getIncompleteReason());
        }
        if (entity.getManualCorrectionNote() == null) {
          statement.bindNull(20);
        } else {
          statement.bindString(20, entity.getManualCorrectionNote());
        }
        if (entity.getCorrectedAtMs() == null) {
          statement.bindNull(21);
        } else {
          statement.bindLong(21, entity.getCorrectedAtMs());
        }
        if (entity.getParentMergedFromIds() == null) {
          statement.bindNull(22);
        } else {
          statement.bindString(22, entity.getParentMergedFromIds());
        }
        if (entity.getNotes() == null) {
          statement.bindNull(23);
        } else {
          statement.bindString(23, entity.getNotes());
        }
        statement.bindLong(24, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM trips WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final TripEntity trip, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfTripEntity.insertAndReturnId(trip);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final TripEntity trip, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfTripEntity.handle(trip);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteById(final long tripId, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, tripId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<TripEntity>> observeAllTrips() {
    final String _sql = "SELECT * FROM trips ORDER BY startTimestampMs DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"trips"}, new Callable<List<TripEntity>>() {
      @Override
      @NonNull
      public List<TripEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfStartTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "startTimestampMs");
          final int _cursorIndexOfEndTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "endTimestampMs");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfClassificationConfirmed = CursorUtil.getColumnIndexOrThrow(_cursor, "classificationConfirmed");
          final int _cursorIndexOfDistanceKm = CursorUtil.getColumnIndexOrThrow(_cursor, "distanceKm");
          final int _cursorIndexOfDurationSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "durationSeconds");
          final int _cursorIndexOfEcoIdleStoppedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "ecoIdleStoppedSeconds");
          final int _cursorIndexOfStationaryIdleSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "stationaryIdleSeconds");
          final int _cursorIndexOfEstimatedFuelLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "estimatedFuelLitres");
          final int _cursorIndexOfCalculationMethod = CursorUtil.getColumnIndexOrThrow(_cursor, "calculationMethod");
          final int _cursorIndexOfFuelPricePerLitre = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelPricePerLitre");
          final int _cursorIndexOfFuelExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelExpensePkr");
          final int _cursorIndexOfConfidenceLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "confidenceLevel");
          final int _cursorIndexOfCalibrationVersion = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationVersion");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfHasIncompleteData = CursorUtil.getColumnIndexOrThrow(_cursor, "hasIncompleteData");
          final int _cursorIndexOfIncompleteReason = CursorUtil.getColumnIndexOrThrow(_cursor, "incompleteReason");
          final int _cursorIndexOfManualCorrectionNote = CursorUtil.getColumnIndexOrThrow(_cursor, "manualCorrectionNote");
          final int _cursorIndexOfCorrectedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "correctedAtMs");
          final int _cursorIndexOfParentMergedFromIds = CursorUtil.getColumnIndexOrThrow(_cursor, "parentMergedFromIds");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<TripEntity> _result = new ArrayList<TripEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TripEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpStartTimestampMs;
            _tmpStartTimestampMs = _cursor.getLong(_cursorIndexOfStartTimestampMs);
            final Long _tmpEndTimestampMs;
            if (_cursor.isNull(_cursorIndexOfEndTimestampMs)) {
              _tmpEndTimestampMs = null;
            } else {
              _tmpEndTimestampMs = _cursor.getLong(_cursorIndexOfEndTimestampMs);
            }
            final TripCategory _tmpCategory;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfCategory);
            _tmpCategory = __miraConverters.toTripCategory(_tmp);
            final boolean _tmpClassificationConfirmed;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfClassificationConfirmed);
            _tmpClassificationConfirmed = _tmp_1 != 0;
            final double _tmpDistanceKm;
            _tmpDistanceKm = _cursor.getDouble(_cursorIndexOfDistanceKm);
            final long _tmpDurationSeconds;
            _tmpDurationSeconds = _cursor.getLong(_cursorIndexOfDurationSeconds);
            final long _tmpEcoIdleStoppedSeconds;
            _tmpEcoIdleStoppedSeconds = _cursor.getLong(_cursorIndexOfEcoIdleStoppedSeconds);
            final long _tmpStationaryIdleSeconds;
            _tmpStationaryIdleSeconds = _cursor.getLong(_cursorIndexOfStationaryIdleSeconds);
            final double _tmpEstimatedFuelLitres;
            _tmpEstimatedFuelLitres = _cursor.getDouble(_cursorIndexOfEstimatedFuelLitres);
            final FuelCalculationMethod _tmpCalculationMethod;
            final String _tmp_2;
            _tmp_2 = _cursor.getString(_cursorIndexOfCalculationMethod);
            _tmpCalculationMethod = __miraConverters.toCalcMethod(_tmp_2);
            final double _tmpFuelPricePerLitre;
            _tmpFuelPricePerLitre = _cursor.getDouble(_cursorIndexOfFuelPricePerLitre);
            final double _tmpFuelExpensePkr;
            _tmpFuelExpensePkr = _cursor.getDouble(_cursorIndexOfFuelExpensePkr);
            final ConfidenceLevel _tmpConfidenceLevel;
            final String _tmp_3;
            _tmp_3 = _cursor.getString(_cursorIndexOfConfidenceLevel);
            _tmpConfidenceLevel = __miraConverters.toConfidence(_tmp_3);
            final int _tmpCalibrationVersion;
            _tmpCalibrationVersion = _cursor.getInt(_cursorIndexOfCalibrationVersion);
            final boolean _tmpIsCompleted;
            final int _tmp_4;
            _tmp_4 = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp_4 != 0;
            final boolean _tmpHasIncompleteData;
            final int _tmp_5;
            _tmp_5 = _cursor.getInt(_cursorIndexOfHasIncompleteData);
            _tmpHasIncompleteData = _tmp_5 != 0;
            final String _tmpIncompleteReason;
            if (_cursor.isNull(_cursorIndexOfIncompleteReason)) {
              _tmpIncompleteReason = null;
            } else {
              _tmpIncompleteReason = _cursor.getString(_cursorIndexOfIncompleteReason);
            }
            final String _tmpManualCorrectionNote;
            if (_cursor.isNull(_cursorIndexOfManualCorrectionNote)) {
              _tmpManualCorrectionNote = null;
            } else {
              _tmpManualCorrectionNote = _cursor.getString(_cursorIndexOfManualCorrectionNote);
            }
            final Long _tmpCorrectedAtMs;
            if (_cursor.isNull(_cursorIndexOfCorrectedAtMs)) {
              _tmpCorrectedAtMs = null;
            } else {
              _tmpCorrectedAtMs = _cursor.getLong(_cursorIndexOfCorrectedAtMs);
            }
            final String _tmpParentMergedFromIds;
            if (_cursor.isNull(_cursorIndexOfParentMergedFromIds)) {
              _tmpParentMergedFromIds = null;
            } else {
              _tmpParentMergedFromIds = _cursor.getString(_cursorIndexOfParentMergedFromIds);
            }
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _item = new TripEntity(_tmpId,_tmpVehicleId,_tmpStartTimestampMs,_tmpEndTimestampMs,_tmpCategory,_tmpClassificationConfirmed,_tmpDistanceKm,_tmpDurationSeconds,_tmpEcoIdleStoppedSeconds,_tmpStationaryIdleSeconds,_tmpEstimatedFuelLitres,_tmpCalculationMethod,_tmpFuelPricePerLitre,_tmpFuelExpensePkr,_tmpConfidenceLevel,_tmpCalibrationVersion,_tmpIsCompleted,_tmpHasIncompleteData,_tmpIncompleteReason,_tmpManualCorrectionNote,_tmpCorrectedAtMs,_tmpParentMergedFromIds,_tmpNotes);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<TripEntity>> observeTripsByCategory(final TripCategory category) {
    final String _sql = "SELECT * FROM trips WHERE category = ? ORDER BY startTimestampMs DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    final String _tmp = __miraConverters.fromTripCategory(category);
    _statement.bindString(_argIndex, _tmp);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"trips"}, new Callable<List<TripEntity>>() {
      @Override
      @NonNull
      public List<TripEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfStartTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "startTimestampMs");
          final int _cursorIndexOfEndTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "endTimestampMs");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfClassificationConfirmed = CursorUtil.getColumnIndexOrThrow(_cursor, "classificationConfirmed");
          final int _cursorIndexOfDistanceKm = CursorUtil.getColumnIndexOrThrow(_cursor, "distanceKm");
          final int _cursorIndexOfDurationSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "durationSeconds");
          final int _cursorIndexOfEcoIdleStoppedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "ecoIdleStoppedSeconds");
          final int _cursorIndexOfStationaryIdleSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "stationaryIdleSeconds");
          final int _cursorIndexOfEstimatedFuelLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "estimatedFuelLitres");
          final int _cursorIndexOfCalculationMethod = CursorUtil.getColumnIndexOrThrow(_cursor, "calculationMethod");
          final int _cursorIndexOfFuelPricePerLitre = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelPricePerLitre");
          final int _cursorIndexOfFuelExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelExpensePkr");
          final int _cursorIndexOfConfidenceLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "confidenceLevel");
          final int _cursorIndexOfCalibrationVersion = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationVersion");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfHasIncompleteData = CursorUtil.getColumnIndexOrThrow(_cursor, "hasIncompleteData");
          final int _cursorIndexOfIncompleteReason = CursorUtil.getColumnIndexOrThrow(_cursor, "incompleteReason");
          final int _cursorIndexOfManualCorrectionNote = CursorUtil.getColumnIndexOrThrow(_cursor, "manualCorrectionNote");
          final int _cursorIndexOfCorrectedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "correctedAtMs");
          final int _cursorIndexOfParentMergedFromIds = CursorUtil.getColumnIndexOrThrow(_cursor, "parentMergedFromIds");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<TripEntity> _result = new ArrayList<TripEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TripEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpStartTimestampMs;
            _tmpStartTimestampMs = _cursor.getLong(_cursorIndexOfStartTimestampMs);
            final Long _tmpEndTimestampMs;
            if (_cursor.isNull(_cursorIndexOfEndTimestampMs)) {
              _tmpEndTimestampMs = null;
            } else {
              _tmpEndTimestampMs = _cursor.getLong(_cursorIndexOfEndTimestampMs);
            }
            final TripCategory _tmpCategory;
            final String _tmp_1;
            _tmp_1 = _cursor.getString(_cursorIndexOfCategory);
            _tmpCategory = __miraConverters.toTripCategory(_tmp_1);
            final boolean _tmpClassificationConfirmed;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfClassificationConfirmed);
            _tmpClassificationConfirmed = _tmp_2 != 0;
            final double _tmpDistanceKm;
            _tmpDistanceKm = _cursor.getDouble(_cursorIndexOfDistanceKm);
            final long _tmpDurationSeconds;
            _tmpDurationSeconds = _cursor.getLong(_cursorIndexOfDurationSeconds);
            final long _tmpEcoIdleStoppedSeconds;
            _tmpEcoIdleStoppedSeconds = _cursor.getLong(_cursorIndexOfEcoIdleStoppedSeconds);
            final long _tmpStationaryIdleSeconds;
            _tmpStationaryIdleSeconds = _cursor.getLong(_cursorIndexOfStationaryIdleSeconds);
            final double _tmpEstimatedFuelLitres;
            _tmpEstimatedFuelLitres = _cursor.getDouble(_cursorIndexOfEstimatedFuelLitres);
            final FuelCalculationMethod _tmpCalculationMethod;
            final String _tmp_3;
            _tmp_3 = _cursor.getString(_cursorIndexOfCalculationMethod);
            _tmpCalculationMethod = __miraConverters.toCalcMethod(_tmp_3);
            final double _tmpFuelPricePerLitre;
            _tmpFuelPricePerLitre = _cursor.getDouble(_cursorIndexOfFuelPricePerLitre);
            final double _tmpFuelExpensePkr;
            _tmpFuelExpensePkr = _cursor.getDouble(_cursorIndexOfFuelExpensePkr);
            final ConfidenceLevel _tmpConfidenceLevel;
            final String _tmp_4;
            _tmp_4 = _cursor.getString(_cursorIndexOfConfidenceLevel);
            _tmpConfidenceLevel = __miraConverters.toConfidence(_tmp_4);
            final int _tmpCalibrationVersion;
            _tmpCalibrationVersion = _cursor.getInt(_cursorIndexOfCalibrationVersion);
            final boolean _tmpIsCompleted;
            final int _tmp_5;
            _tmp_5 = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp_5 != 0;
            final boolean _tmpHasIncompleteData;
            final int _tmp_6;
            _tmp_6 = _cursor.getInt(_cursorIndexOfHasIncompleteData);
            _tmpHasIncompleteData = _tmp_6 != 0;
            final String _tmpIncompleteReason;
            if (_cursor.isNull(_cursorIndexOfIncompleteReason)) {
              _tmpIncompleteReason = null;
            } else {
              _tmpIncompleteReason = _cursor.getString(_cursorIndexOfIncompleteReason);
            }
            final String _tmpManualCorrectionNote;
            if (_cursor.isNull(_cursorIndexOfManualCorrectionNote)) {
              _tmpManualCorrectionNote = null;
            } else {
              _tmpManualCorrectionNote = _cursor.getString(_cursorIndexOfManualCorrectionNote);
            }
            final Long _tmpCorrectedAtMs;
            if (_cursor.isNull(_cursorIndexOfCorrectedAtMs)) {
              _tmpCorrectedAtMs = null;
            } else {
              _tmpCorrectedAtMs = _cursor.getLong(_cursorIndexOfCorrectedAtMs);
            }
            final String _tmpParentMergedFromIds;
            if (_cursor.isNull(_cursorIndexOfParentMergedFromIds)) {
              _tmpParentMergedFromIds = null;
            } else {
              _tmpParentMergedFromIds = _cursor.getString(_cursorIndexOfParentMergedFromIds);
            }
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _item = new TripEntity(_tmpId,_tmpVehicleId,_tmpStartTimestampMs,_tmpEndTimestampMs,_tmpCategory,_tmpClassificationConfirmed,_tmpDistanceKm,_tmpDurationSeconds,_tmpEcoIdleStoppedSeconds,_tmpStationaryIdleSeconds,_tmpEstimatedFuelLitres,_tmpCalculationMethod,_tmpFuelPricePerLitre,_tmpFuelExpensePkr,_tmpConfidenceLevel,_tmpCalibrationVersion,_tmpIsCompleted,_tmpHasIncompleteData,_tmpIncompleteReason,_tmpManualCorrectionNote,_tmpCorrectedAtMs,_tmpParentMergedFromIds,_tmpNotes);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getActiveUnfinishedTrip(final Continuation<? super TripEntity> $completion) {
    final String _sql = "SELECT * FROM trips WHERE isCompleted = 0 ORDER BY startTimestampMs DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<TripEntity>() {
      @Override
      @Nullable
      public TripEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfStartTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "startTimestampMs");
          final int _cursorIndexOfEndTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "endTimestampMs");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfClassificationConfirmed = CursorUtil.getColumnIndexOrThrow(_cursor, "classificationConfirmed");
          final int _cursorIndexOfDistanceKm = CursorUtil.getColumnIndexOrThrow(_cursor, "distanceKm");
          final int _cursorIndexOfDurationSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "durationSeconds");
          final int _cursorIndexOfEcoIdleStoppedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "ecoIdleStoppedSeconds");
          final int _cursorIndexOfStationaryIdleSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "stationaryIdleSeconds");
          final int _cursorIndexOfEstimatedFuelLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "estimatedFuelLitres");
          final int _cursorIndexOfCalculationMethod = CursorUtil.getColumnIndexOrThrow(_cursor, "calculationMethod");
          final int _cursorIndexOfFuelPricePerLitre = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelPricePerLitre");
          final int _cursorIndexOfFuelExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelExpensePkr");
          final int _cursorIndexOfConfidenceLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "confidenceLevel");
          final int _cursorIndexOfCalibrationVersion = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationVersion");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfHasIncompleteData = CursorUtil.getColumnIndexOrThrow(_cursor, "hasIncompleteData");
          final int _cursorIndexOfIncompleteReason = CursorUtil.getColumnIndexOrThrow(_cursor, "incompleteReason");
          final int _cursorIndexOfManualCorrectionNote = CursorUtil.getColumnIndexOrThrow(_cursor, "manualCorrectionNote");
          final int _cursorIndexOfCorrectedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "correctedAtMs");
          final int _cursorIndexOfParentMergedFromIds = CursorUtil.getColumnIndexOrThrow(_cursor, "parentMergedFromIds");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final TripEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpStartTimestampMs;
            _tmpStartTimestampMs = _cursor.getLong(_cursorIndexOfStartTimestampMs);
            final Long _tmpEndTimestampMs;
            if (_cursor.isNull(_cursorIndexOfEndTimestampMs)) {
              _tmpEndTimestampMs = null;
            } else {
              _tmpEndTimestampMs = _cursor.getLong(_cursorIndexOfEndTimestampMs);
            }
            final TripCategory _tmpCategory;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfCategory);
            _tmpCategory = __miraConverters.toTripCategory(_tmp);
            final boolean _tmpClassificationConfirmed;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfClassificationConfirmed);
            _tmpClassificationConfirmed = _tmp_1 != 0;
            final double _tmpDistanceKm;
            _tmpDistanceKm = _cursor.getDouble(_cursorIndexOfDistanceKm);
            final long _tmpDurationSeconds;
            _tmpDurationSeconds = _cursor.getLong(_cursorIndexOfDurationSeconds);
            final long _tmpEcoIdleStoppedSeconds;
            _tmpEcoIdleStoppedSeconds = _cursor.getLong(_cursorIndexOfEcoIdleStoppedSeconds);
            final long _tmpStationaryIdleSeconds;
            _tmpStationaryIdleSeconds = _cursor.getLong(_cursorIndexOfStationaryIdleSeconds);
            final double _tmpEstimatedFuelLitres;
            _tmpEstimatedFuelLitres = _cursor.getDouble(_cursorIndexOfEstimatedFuelLitres);
            final FuelCalculationMethod _tmpCalculationMethod;
            final String _tmp_2;
            _tmp_2 = _cursor.getString(_cursorIndexOfCalculationMethod);
            _tmpCalculationMethod = __miraConverters.toCalcMethod(_tmp_2);
            final double _tmpFuelPricePerLitre;
            _tmpFuelPricePerLitre = _cursor.getDouble(_cursorIndexOfFuelPricePerLitre);
            final double _tmpFuelExpensePkr;
            _tmpFuelExpensePkr = _cursor.getDouble(_cursorIndexOfFuelExpensePkr);
            final ConfidenceLevel _tmpConfidenceLevel;
            final String _tmp_3;
            _tmp_3 = _cursor.getString(_cursorIndexOfConfidenceLevel);
            _tmpConfidenceLevel = __miraConverters.toConfidence(_tmp_3);
            final int _tmpCalibrationVersion;
            _tmpCalibrationVersion = _cursor.getInt(_cursorIndexOfCalibrationVersion);
            final boolean _tmpIsCompleted;
            final int _tmp_4;
            _tmp_4 = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp_4 != 0;
            final boolean _tmpHasIncompleteData;
            final int _tmp_5;
            _tmp_5 = _cursor.getInt(_cursorIndexOfHasIncompleteData);
            _tmpHasIncompleteData = _tmp_5 != 0;
            final String _tmpIncompleteReason;
            if (_cursor.isNull(_cursorIndexOfIncompleteReason)) {
              _tmpIncompleteReason = null;
            } else {
              _tmpIncompleteReason = _cursor.getString(_cursorIndexOfIncompleteReason);
            }
            final String _tmpManualCorrectionNote;
            if (_cursor.isNull(_cursorIndexOfManualCorrectionNote)) {
              _tmpManualCorrectionNote = null;
            } else {
              _tmpManualCorrectionNote = _cursor.getString(_cursorIndexOfManualCorrectionNote);
            }
            final Long _tmpCorrectedAtMs;
            if (_cursor.isNull(_cursorIndexOfCorrectedAtMs)) {
              _tmpCorrectedAtMs = null;
            } else {
              _tmpCorrectedAtMs = _cursor.getLong(_cursorIndexOfCorrectedAtMs);
            }
            final String _tmpParentMergedFromIds;
            if (_cursor.isNull(_cursorIndexOfParentMergedFromIds)) {
              _tmpParentMergedFromIds = null;
            } else {
              _tmpParentMergedFromIds = _cursor.getString(_cursorIndexOfParentMergedFromIds);
            }
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _result = new TripEntity(_tmpId,_tmpVehicleId,_tmpStartTimestampMs,_tmpEndTimestampMs,_tmpCategory,_tmpClassificationConfirmed,_tmpDistanceKm,_tmpDurationSeconds,_tmpEcoIdleStoppedSeconds,_tmpStationaryIdleSeconds,_tmpEstimatedFuelLitres,_tmpCalculationMethod,_tmpFuelPricePerLitre,_tmpFuelExpensePkr,_tmpConfidenceLevel,_tmpCalibrationVersion,_tmpIsCompleted,_tmpHasIncompleteData,_tmpIncompleteReason,_tmpManualCorrectionNote,_tmpCorrectedAtMs,_tmpParentMergedFromIds,_tmpNotes);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getById(final long tripId, final Continuation<? super TripEntity> $completion) {
    final String _sql = "SELECT * FROM trips WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tripId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<TripEntity>() {
      @Override
      @Nullable
      public TripEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfStartTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "startTimestampMs");
          final int _cursorIndexOfEndTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "endTimestampMs");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfClassificationConfirmed = CursorUtil.getColumnIndexOrThrow(_cursor, "classificationConfirmed");
          final int _cursorIndexOfDistanceKm = CursorUtil.getColumnIndexOrThrow(_cursor, "distanceKm");
          final int _cursorIndexOfDurationSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "durationSeconds");
          final int _cursorIndexOfEcoIdleStoppedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "ecoIdleStoppedSeconds");
          final int _cursorIndexOfStationaryIdleSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "stationaryIdleSeconds");
          final int _cursorIndexOfEstimatedFuelLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "estimatedFuelLitres");
          final int _cursorIndexOfCalculationMethod = CursorUtil.getColumnIndexOrThrow(_cursor, "calculationMethod");
          final int _cursorIndexOfFuelPricePerLitre = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelPricePerLitre");
          final int _cursorIndexOfFuelExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelExpensePkr");
          final int _cursorIndexOfConfidenceLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "confidenceLevel");
          final int _cursorIndexOfCalibrationVersion = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationVersion");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfHasIncompleteData = CursorUtil.getColumnIndexOrThrow(_cursor, "hasIncompleteData");
          final int _cursorIndexOfIncompleteReason = CursorUtil.getColumnIndexOrThrow(_cursor, "incompleteReason");
          final int _cursorIndexOfManualCorrectionNote = CursorUtil.getColumnIndexOrThrow(_cursor, "manualCorrectionNote");
          final int _cursorIndexOfCorrectedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "correctedAtMs");
          final int _cursorIndexOfParentMergedFromIds = CursorUtil.getColumnIndexOrThrow(_cursor, "parentMergedFromIds");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final TripEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpStartTimestampMs;
            _tmpStartTimestampMs = _cursor.getLong(_cursorIndexOfStartTimestampMs);
            final Long _tmpEndTimestampMs;
            if (_cursor.isNull(_cursorIndexOfEndTimestampMs)) {
              _tmpEndTimestampMs = null;
            } else {
              _tmpEndTimestampMs = _cursor.getLong(_cursorIndexOfEndTimestampMs);
            }
            final TripCategory _tmpCategory;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfCategory);
            _tmpCategory = __miraConverters.toTripCategory(_tmp);
            final boolean _tmpClassificationConfirmed;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfClassificationConfirmed);
            _tmpClassificationConfirmed = _tmp_1 != 0;
            final double _tmpDistanceKm;
            _tmpDistanceKm = _cursor.getDouble(_cursorIndexOfDistanceKm);
            final long _tmpDurationSeconds;
            _tmpDurationSeconds = _cursor.getLong(_cursorIndexOfDurationSeconds);
            final long _tmpEcoIdleStoppedSeconds;
            _tmpEcoIdleStoppedSeconds = _cursor.getLong(_cursorIndexOfEcoIdleStoppedSeconds);
            final long _tmpStationaryIdleSeconds;
            _tmpStationaryIdleSeconds = _cursor.getLong(_cursorIndexOfStationaryIdleSeconds);
            final double _tmpEstimatedFuelLitres;
            _tmpEstimatedFuelLitres = _cursor.getDouble(_cursorIndexOfEstimatedFuelLitres);
            final FuelCalculationMethod _tmpCalculationMethod;
            final String _tmp_2;
            _tmp_2 = _cursor.getString(_cursorIndexOfCalculationMethod);
            _tmpCalculationMethod = __miraConverters.toCalcMethod(_tmp_2);
            final double _tmpFuelPricePerLitre;
            _tmpFuelPricePerLitre = _cursor.getDouble(_cursorIndexOfFuelPricePerLitre);
            final double _tmpFuelExpensePkr;
            _tmpFuelExpensePkr = _cursor.getDouble(_cursorIndexOfFuelExpensePkr);
            final ConfidenceLevel _tmpConfidenceLevel;
            final String _tmp_3;
            _tmp_3 = _cursor.getString(_cursorIndexOfConfidenceLevel);
            _tmpConfidenceLevel = __miraConverters.toConfidence(_tmp_3);
            final int _tmpCalibrationVersion;
            _tmpCalibrationVersion = _cursor.getInt(_cursorIndexOfCalibrationVersion);
            final boolean _tmpIsCompleted;
            final int _tmp_4;
            _tmp_4 = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp_4 != 0;
            final boolean _tmpHasIncompleteData;
            final int _tmp_5;
            _tmp_5 = _cursor.getInt(_cursorIndexOfHasIncompleteData);
            _tmpHasIncompleteData = _tmp_5 != 0;
            final String _tmpIncompleteReason;
            if (_cursor.isNull(_cursorIndexOfIncompleteReason)) {
              _tmpIncompleteReason = null;
            } else {
              _tmpIncompleteReason = _cursor.getString(_cursorIndexOfIncompleteReason);
            }
            final String _tmpManualCorrectionNote;
            if (_cursor.isNull(_cursorIndexOfManualCorrectionNote)) {
              _tmpManualCorrectionNote = null;
            } else {
              _tmpManualCorrectionNote = _cursor.getString(_cursorIndexOfManualCorrectionNote);
            }
            final Long _tmpCorrectedAtMs;
            if (_cursor.isNull(_cursorIndexOfCorrectedAtMs)) {
              _tmpCorrectedAtMs = null;
            } else {
              _tmpCorrectedAtMs = _cursor.getLong(_cursorIndexOfCorrectedAtMs);
            }
            final String _tmpParentMergedFromIds;
            if (_cursor.isNull(_cursorIndexOfParentMergedFromIds)) {
              _tmpParentMergedFromIds = null;
            } else {
              _tmpParentMergedFromIds = _cursor.getString(_cursorIndexOfParentMergedFromIds);
            }
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _result = new TripEntity(_tmpId,_tmpVehicleId,_tmpStartTimestampMs,_tmpEndTimestampMs,_tmpCategory,_tmpClassificationConfirmed,_tmpDistanceKm,_tmpDurationSeconds,_tmpEcoIdleStoppedSeconds,_tmpStationaryIdleSeconds,_tmpEstimatedFuelLitres,_tmpCalculationMethod,_tmpFuelPricePerLitre,_tmpFuelExpensePkr,_tmpConfidenceLevel,_tmpCalibrationVersion,_tmpIsCompleted,_tmpHasIncompleteData,_tmpIncompleteReason,_tmpManualCorrectionNote,_tmpCorrectedAtMs,_tmpParentMergedFromIds,_tmpNotes);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getTripsInRange(final long fromMs, final long toMs,
      final Continuation<? super List<TripEntity>> $completion) {
    final String _sql = "SELECT * FROM trips WHERE startTimestampMs BETWEEN ? AND ? ORDER BY startTimestampMs DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, fromMs);
    _argIndex = 2;
    _statement.bindLong(_argIndex, toMs);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<TripEntity>>() {
      @Override
      @NonNull
      public List<TripEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfStartTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "startTimestampMs");
          final int _cursorIndexOfEndTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "endTimestampMs");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfClassificationConfirmed = CursorUtil.getColumnIndexOrThrow(_cursor, "classificationConfirmed");
          final int _cursorIndexOfDistanceKm = CursorUtil.getColumnIndexOrThrow(_cursor, "distanceKm");
          final int _cursorIndexOfDurationSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "durationSeconds");
          final int _cursorIndexOfEcoIdleStoppedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "ecoIdleStoppedSeconds");
          final int _cursorIndexOfStationaryIdleSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "stationaryIdleSeconds");
          final int _cursorIndexOfEstimatedFuelLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "estimatedFuelLitres");
          final int _cursorIndexOfCalculationMethod = CursorUtil.getColumnIndexOrThrow(_cursor, "calculationMethod");
          final int _cursorIndexOfFuelPricePerLitre = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelPricePerLitre");
          final int _cursorIndexOfFuelExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelExpensePkr");
          final int _cursorIndexOfConfidenceLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "confidenceLevel");
          final int _cursorIndexOfCalibrationVersion = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationVersion");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfHasIncompleteData = CursorUtil.getColumnIndexOrThrow(_cursor, "hasIncompleteData");
          final int _cursorIndexOfIncompleteReason = CursorUtil.getColumnIndexOrThrow(_cursor, "incompleteReason");
          final int _cursorIndexOfManualCorrectionNote = CursorUtil.getColumnIndexOrThrow(_cursor, "manualCorrectionNote");
          final int _cursorIndexOfCorrectedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "correctedAtMs");
          final int _cursorIndexOfParentMergedFromIds = CursorUtil.getColumnIndexOrThrow(_cursor, "parentMergedFromIds");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<TripEntity> _result = new ArrayList<TripEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TripEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpStartTimestampMs;
            _tmpStartTimestampMs = _cursor.getLong(_cursorIndexOfStartTimestampMs);
            final Long _tmpEndTimestampMs;
            if (_cursor.isNull(_cursorIndexOfEndTimestampMs)) {
              _tmpEndTimestampMs = null;
            } else {
              _tmpEndTimestampMs = _cursor.getLong(_cursorIndexOfEndTimestampMs);
            }
            final TripCategory _tmpCategory;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfCategory);
            _tmpCategory = __miraConverters.toTripCategory(_tmp);
            final boolean _tmpClassificationConfirmed;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfClassificationConfirmed);
            _tmpClassificationConfirmed = _tmp_1 != 0;
            final double _tmpDistanceKm;
            _tmpDistanceKm = _cursor.getDouble(_cursorIndexOfDistanceKm);
            final long _tmpDurationSeconds;
            _tmpDurationSeconds = _cursor.getLong(_cursorIndexOfDurationSeconds);
            final long _tmpEcoIdleStoppedSeconds;
            _tmpEcoIdleStoppedSeconds = _cursor.getLong(_cursorIndexOfEcoIdleStoppedSeconds);
            final long _tmpStationaryIdleSeconds;
            _tmpStationaryIdleSeconds = _cursor.getLong(_cursorIndexOfStationaryIdleSeconds);
            final double _tmpEstimatedFuelLitres;
            _tmpEstimatedFuelLitres = _cursor.getDouble(_cursorIndexOfEstimatedFuelLitres);
            final FuelCalculationMethod _tmpCalculationMethod;
            final String _tmp_2;
            _tmp_2 = _cursor.getString(_cursorIndexOfCalculationMethod);
            _tmpCalculationMethod = __miraConverters.toCalcMethod(_tmp_2);
            final double _tmpFuelPricePerLitre;
            _tmpFuelPricePerLitre = _cursor.getDouble(_cursorIndexOfFuelPricePerLitre);
            final double _tmpFuelExpensePkr;
            _tmpFuelExpensePkr = _cursor.getDouble(_cursorIndexOfFuelExpensePkr);
            final ConfidenceLevel _tmpConfidenceLevel;
            final String _tmp_3;
            _tmp_3 = _cursor.getString(_cursorIndexOfConfidenceLevel);
            _tmpConfidenceLevel = __miraConverters.toConfidence(_tmp_3);
            final int _tmpCalibrationVersion;
            _tmpCalibrationVersion = _cursor.getInt(_cursorIndexOfCalibrationVersion);
            final boolean _tmpIsCompleted;
            final int _tmp_4;
            _tmp_4 = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp_4 != 0;
            final boolean _tmpHasIncompleteData;
            final int _tmp_5;
            _tmp_5 = _cursor.getInt(_cursorIndexOfHasIncompleteData);
            _tmpHasIncompleteData = _tmp_5 != 0;
            final String _tmpIncompleteReason;
            if (_cursor.isNull(_cursorIndexOfIncompleteReason)) {
              _tmpIncompleteReason = null;
            } else {
              _tmpIncompleteReason = _cursor.getString(_cursorIndexOfIncompleteReason);
            }
            final String _tmpManualCorrectionNote;
            if (_cursor.isNull(_cursorIndexOfManualCorrectionNote)) {
              _tmpManualCorrectionNote = null;
            } else {
              _tmpManualCorrectionNote = _cursor.getString(_cursorIndexOfManualCorrectionNote);
            }
            final Long _tmpCorrectedAtMs;
            if (_cursor.isNull(_cursorIndexOfCorrectedAtMs)) {
              _tmpCorrectedAtMs = null;
            } else {
              _tmpCorrectedAtMs = _cursor.getLong(_cursorIndexOfCorrectedAtMs);
            }
            final String _tmpParentMergedFromIds;
            if (_cursor.isNull(_cursorIndexOfParentMergedFromIds)) {
              _tmpParentMergedFromIds = null;
            } else {
              _tmpParentMergedFromIds = _cursor.getString(_cursorIndexOfParentMergedFromIds);
            }
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _item = new TripEntity(_tmpId,_tmpVehicleId,_tmpStartTimestampMs,_tmpEndTimestampMs,_tmpCategory,_tmpClassificationConfirmed,_tmpDistanceKm,_tmpDurationSeconds,_tmpEcoIdleStoppedSeconds,_tmpStationaryIdleSeconds,_tmpEstimatedFuelLitres,_tmpCalculationMethod,_tmpFuelPricePerLitre,_tmpFuelExpensePkr,_tmpConfidenceLevel,_tmpCalibrationVersion,_tmpIsCompleted,_tmpHasIncompleteData,_tmpIncompleteReason,_tmpManualCorrectionNote,_tmpCorrectedAtMs,_tmpParentMergedFromIds,_tmpNotes);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<TripEntity>> observeTripsInRange(final long fromMs, final long toMs) {
    final String _sql = "SELECT * FROM trips WHERE startTimestampMs BETWEEN ? AND ? ORDER BY startTimestampMs DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, fromMs);
    _argIndex = 2;
    _statement.bindLong(_argIndex, toMs);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"trips"}, new Callable<List<TripEntity>>() {
      @Override
      @NonNull
      public List<TripEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfStartTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "startTimestampMs");
          final int _cursorIndexOfEndTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "endTimestampMs");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfClassificationConfirmed = CursorUtil.getColumnIndexOrThrow(_cursor, "classificationConfirmed");
          final int _cursorIndexOfDistanceKm = CursorUtil.getColumnIndexOrThrow(_cursor, "distanceKm");
          final int _cursorIndexOfDurationSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "durationSeconds");
          final int _cursorIndexOfEcoIdleStoppedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "ecoIdleStoppedSeconds");
          final int _cursorIndexOfStationaryIdleSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "stationaryIdleSeconds");
          final int _cursorIndexOfEstimatedFuelLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "estimatedFuelLitres");
          final int _cursorIndexOfCalculationMethod = CursorUtil.getColumnIndexOrThrow(_cursor, "calculationMethod");
          final int _cursorIndexOfFuelPricePerLitre = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelPricePerLitre");
          final int _cursorIndexOfFuelExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelExpensePkr");
          final int _cursorIndexOfConfidenceLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "confidenceLevel");
          final int _cursorIndexOfCalibrationVersion = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationVersion");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfHasIncompleteData = CursorUtil.getColumnIndexOrThrow(_cursor, "hasIncompleteData");
          final int _cursorIndexOfIncompleteReason = CursorUtil.getColumnIndexOrThrow(_cursor, "incompleteReason");
          final int _cursorIndexOfManualCorrectionNote = CursorUtil.getColumnIndexOrThrow(_cursor, "manualCorrectionNote");
          final int _cursorIndexOfCorrectedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "correctedAtMs");
          final int _cursorIndexOfParentMergedFromIds = CursorUtil.getColumnIndexOrThrow(_cursor, "parentMergedFromIds");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<TripEntity> _result = new ArrayList<TripEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TripEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpStartTimestampMs;
            _tmpStartTimestampMs = _cursor.getLong(_cursorIndexOfStartTimestampMs);
            final Long _tmpEndTimestampMs;
            if (_cursor.isNull(_cursorIndexOfEndTimestampMs)) {
              _tmpEndTimestampMs = null;
            } else {
              _tmpEndTimestampMs = _cursor.getLong(_cursorIndexOfEndTimestampMs);
            }
            final TripCategory _tmpCategory;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfCategory);
            _tmpCategory = __miraConverters.toTripCategory(_tmp);
            final boolean _tmpClassificationConfirmed;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfClassificationConfirmed);
            _tmpClassificationConfirmed = _tmp_1 != 0;
            final double _tmpDistanceKm;
            _tmpDistanceKm = _cursor.getDouble(_cursorIndexOfDistanceKm);
            final long _tmpDurationSeconds;
            _tmpDurationSeconds = _cursor.getLong(_cursorIndexOfDurationSeconds);
            final long _tmpEcoIdleStoppedSeconds;
            _tmpEcoIdleStoppedSeconds = _cursor.getLong(_cursorIndexOfEcoIdleStoppedSeconds);
            final long _tmpStationaryIdleSeconds;
            _tmpStationaryIdleSeconds = _cursor.getLong(_cursorIndexOfStationaryIdleSeconds);
            final double _tmpEstimatedFuelLitres;
            _tmpEstimatedFuelLitres = _cursor.getDouble(_cursorIndexOfEstimatedFuelLitres);
            final FuelCalculationMethod _tmpCalculationMethod;
            final String _tmp_2;
            _tmp_2 = _cursor.getString(_cursorIndexOfCalculationMethod);
            _tmpCalculationMethod = __miraConverters.toCalcMethod(_tmp_2);
            final double _tmpFuelPricePerLitre;
            _tmpFuelPricePerLitre = _cursor.getDouble(_cursorIndexOfFuelPricePerLitre);
            final double _tmpFuelExpensePkr;
            _tmpFuelExpensePkr = _cursor.getDouble(_cursorIndexOfFuelExpensePkr);
            final ConfidenceLevel _tmpConfidenceLevel;
            final String _tmp_3;
            _tmp_3 = _cursor.getString(_cursorIndexOfConfidenceLevel);
            _tmpConfidenceLevel = __miraConverters.toConfidence(_tmp_3);
            final int _tmpCalibrationVersion;
            _tmpCalibrationVersion = _cursor.getInt(_cursorIndexOfCalibrationVersion);
            final boolean _tmpIsCompleted;
            final int _tmp_4;
            _tmp_4 = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp_4 != 0;
            final boolean _tmpHasIncompleteData;
            final int _tmp_5;
            _tmp_5 = _cursor.getInt(_cursorIndexOfHasIncompleteData);
            _tmpHasIncompleteData = _tmp_5 != 0;
            final String _tmpIncompleteReason;
            if (_cursor.isNull(_cursorIndexOfIncompleteReason)) {
              _tmpIncompleteReason = null;
            } else {
              _tmpIncompleteReason = _cursor.getString(_cursorIndexOfIncompleteReason);
            }
            final String _tmpManualCorrectionNote;
            if (_cursor.isNull(_cursorIndexOfManualCorrectionNote)) {
              _tmpManualCorrectionNote = null;
            } else {
              _tmpManualCorrectionNote = _cursor.getString(_cursorIndexOfManualCorrectionNote);
            }
            final Long _tmpCorrectedAtMs;
            if (_cursor.isNull(_cursorIndexOfCorrectedAtMs)) {
              _tmpCorrectedAtMs = null;
            } else {
              _tmpCorrectedAtMs = _cursor.getLong(_cursorIndexOfCorrectedAtMs);
            }
            final String _tmpParentMergedFromIds;
            if (_cursor.isNull(_cursorIndexOfParentMergedFromIds)) {
              _tmpParentMergedFromIds = null;
            } else {
              _tmpParentMergedFromIds = _cursor.getString(_cursorIndexOfParentMergedFromIds);
            }
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _item = new TripEntity(_tmpId,_tmpVehicleId,_tmpStartTimestampMs,_tmpEndTimestampMs,_tmpCategory,_tmpClassificationConfirmed,_tmpDistanceKm,_tmpDurationSeconds,_tmpEcoIdleStoppedSeconds,_tmpStationaryIdleSeconds,_tmpEstimatedFuelLitres,_tmpCalculationMethod,_tmpFuelPricePerLitre,_tmpFuelExpensePkr,_tmpConfidenceLevel,_tmpCalibrationVersion,_tmpIsCompleted,_tmpHasIncompleteData,_tmpIncompleteReason,_tmpManualCorrectionNote,_tmpCorrectedAtMs,_tmpParentMergedFromIds,_tmpNotes);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
