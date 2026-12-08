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
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity;
import com.mirafuel.ledger.database.entity.FillUpRecordEntity;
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
public final class CalibrationDao_Impl implements CalibrationDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<CalibrationProfileEntity> __insertionAdapterOfCalibrationProfileEntity;

  private final EntityInsertionAdapter<FillUpRecordEntity> __insertionAdapterOfFillUpRecordEntity;

  private final EntityDeletionOrUpdateAdapter<FillUpRecordEntity> __updateAdapterOfFillUpRecordEntity;

  public CalibrationDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfCalibrationProfileEntity = new EntityInsertionAdapter<CalibrationProfileEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `calibration_profiles` (`id`,`version`,`vehicleId`,`createdAtMs`,`volumetricEfficiencyBase`,`petrolDensityGPerL`,`stoichiometricAfr`,`calibrationFactor`,`totalActualLitresSampled`,`totalEstimatedLitresSampled`,`fillUpCount`,`isCalibrated`,`notes`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CalibrationProfileEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getVersion());
        statement.bindLong(3, entity.getVehicleId());
        statement.bindLong(4, entity.getCreatedAtMs());
        statement.bindDouble(5, entity.getVolumetricEfficiencyBase());
        statement.bindDouble(6, entity.getPetrolDensityGPerL());
        statement.bindDouble(7, entity.getStoichiometricAfr());
        statement.bindDouble(8, entity.getCalibrationFactor());
        statement.bindDouble(9, entity.getTotalActualLitresSampled());
        statement.bindDouble(10, entity.getTotalEstimatedLitresSampled());
        statement.bindLong(11, entity.getFillUpCount());
        final int _tmp = entity.isCalibrated() ? 1 : 0;
        statement.bindLong(12, _tmp);
        if (entity.getNotes() == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.getNotes());
        }
      }
    };
    this.__insertionAdapterOfFillUpRecordEntity = new EntityInsertionAdapter<FillUpRecordEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `fill_up_records` (`id`,`vehicleId`,`timestampMs`,`odometerKm`,`isFullTank`,`actualLitresPurchased`,`obdEstimatedLitresSinceLastFull`,`pricePerLitrePkr`,`ratioActualToEstimated`,`includedInCalibration`,`notes`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FillUpRecordEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getVehicleId());
        statement.bindLong(3, entity.getTimestampMs());
        statement.bindDouble(4, entity.getOdometerKm());
        final int _tmp = entity.isFullTank() ? 1 : 0;
        statement.bindLong(5, _tmp);
        statement.bindDouble(6, entity.getActualLitresPurchased());
        statement.bindDouble(7, entity.getObdEstimatedLitresSinceLastFull());
        statement.bindDouble(8, entity.getPricePerLitrePkr());
        statement.bindDouble(9, entity.getRatioActualToEstimated());
        final int _tmp_1 = entity.getIncludedInCalibration() ? 1 : 0;
        statement.bindLong(10, _tmp_1);
        if (entity.getNotes() == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.getNotes());
        }
      }
    };
    this.__updateAdapterOfFillUpRecordEntity = new EntityDeletionOrUpdateAdapter<FillUpRecordEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `fill_up_records` SET `id` = ?,`vehicleId` = ?,`timestampMs` = ?,`odometerKm` = ?,`isFullTank` = ?,`actualLitresPurchased` = ?,`obdEstimatedLitresSinceLastFull` = ?,`pricePerLitrePkr` = ?,`ratioActualToEstimated` = ?,`includedInCalibration` = ?,`notes` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FillUpRecordEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getVehicleId());
        statement.bindLong(3, entity.getTimestampMs());
        statement.bindDouble(4, entity.getOdometerKm());
        final int _tmp = entity.isFullTank() ? 1 : 0;
        statement.bindLong(5, _tmp);
        statement.bindDouble(6, entity.getActualLitresPurchased());
        statement.bindDouble(7, entity.getObdEstimatedLitresSinceLastFull());
        statement.bindDouble(8, entity.getPricePerLitrePkr());
        statement.bindDouble(9, entity.getRatioActualToEstimated());
        final int _tmp_1 = entity.getIncludedInCalibration() ? 1 : 0;
        statement.bindLong(10, _tmp_1);
        if (entity.getNotes() == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.getNotes());
        }
        statement.bindLong(12, entity.getId());
      }
    };
  }

  @Override
  public Object insertProfile(final CalibrationProfileEntity profile,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfCalibrationProfileEntity.insertAndReturnId(profile);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertFillUp(final FillUpRecordEntity record,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfFillUpRecordEntity.insertAndReturnId(record);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateFillUp(final FillUpRecordEntity record,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfFillUpRecordEntity.handle(record);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<CalibrationProfileEntity> observeLatestProfile() {
    final String _sql = "SELECT * FROM calibration_profiles ORDER BY version DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"calibration_profiles"}, new Callable<CalibrationProfileEntity>() {
      @Override
      @Nullable
      public CalibrationProfileEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVersion = CursorUtil.getColumnIndexOrThrow(_cursor, "version");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfCreatedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAtMs");
          final int _cursorIndexOfVolumetricEfficiencyBase = CursorUtil.getColumnIndexOrThrow(_cursor, "volumetricEfficiencyBase");
          final int _cursorIndexOfPetrolDensityGPerL = CursorUtil.getColumnIndexOrThrow(_cursor, "petrolDensityGPerL");
          final int _cursorIndexOfStoichiometricAfr = CursorUtil.getColumnIndexOrThrow(_cursor, "stoichiometricAfr");
          final int _cursorIndexOfCalibrationFactor = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationFactor");
          final int _cursorIndexOfTotalActualLitresSampled = CursorUtil.getColumnIndexOrThrow(_cursor, "totalActualLitresSampled");
          final int _cursorIndexOfTotalEstimatedLitresSampled = CursorUtil.getColumnIndexOrThrow(_cursor, "totalEstimatedLitresSampled");
          final int _cursorIndexOfFillUpCount = CursorUtil.getColumnIndexOrThrow(_cursor, "fillUpCount");
          final int _cursorIndexOfIsCalibrated = CursorUtil.getColumnIndexOrThrow(_cursor, "isCalibrated");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final CalibrationProfileEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final int _tmpVersion;
            _tmpVersion = _cursor.getInt(_cursorIndexOfVersion);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpCreatedAtMs;
            _tmpCreatedAtMs = _cursor.getLong(_cursorIndexOfCreatedAtMs);
            final double _tmpVolumetricEfficiencyBase;
            _tmpVolumetricEfficiencyBase = _cursor.getDouble(_cursorIndexOfVolumetricEfficiencyBase);
            final double _tmpPetrolDensityGPerL;
            _tmpPetrolDensityGPerL = _cursor.getDouble(_cursorIndexOfPetrolDensityGPerL);
            final double _tmpStoichiometricAfr;
            _tmpStoichiometricAfr = _cursor.getDouble(_cursorIndexOfStoichiometricAfr);
            final double _tmpCalibrationFactor;
            _tmpCalibrationFactor = _cursor.getDouble(_cursorIndexOfCalibrationFactor);
            final double _tmpTotalActualLitresSampled;
            _tmpTotalActualLitresSampled = _cursor.getDouble(_cursorIndexOfTotalActualLitresSampled);
            final double _tmpTotalEstimatedLitresSampled;
            _tmpTotalEstimatedLitresSampled = _cursor.getDouble(_cursorIndexOfTotalEstimatedLitresSampled);
            final int _tmpFillUpCount;
            _tmpFillUpCount = _cursor.getInt(_cursorIndexOfFillUpCount);
            final boolean _tmpIsCalibrated;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCalibrated);
            _tmpIsCalibrated = _tmp != 0;
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _result = new CalibrationProfileEntity(_tmpId,_tmpVersion,_tmpVehicleId,_tmpCreatedAtMs,_tmpVolumetricEfficiencyBase,_tmpPetrolDensityGPerL,_tmpStoichiometricAfr,_tmpCalibrationFactor,_tmpTotalActualLitresSampled,_tmpTotalEstimatedLitresSampled,_tmpFillUpCount,_tmpIsCalibrated,_tmpNotes);
          } else {
            _result = null;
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
  public Object getLatestProfile(final Continuation<? super CalibrationProfileEntity> $completion) {
    final String _sql = "SELECT * FROM calibration_profiles ORDER BY version DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<CalibrationProfileEntity>() {
      @Override
      @Nullable
      public CalibrationProfileEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVersion = CursorUtil.getColumnIndexOrThrow(_cursor, "version");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfCreatedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAtMs");
          final int _cursorIndexOfVolumetricEfficiencyBase = CursorUtil.getColumnIndexOrThrow(_cursor, "volumetricEfficiencyBase");
          final int _cursorIndexOfPetrolDensityGPerL = CursorUtil.getColumnIndexOrThrow(_cursor, "petrolDensityGPerL");
          final int _cursorIndexOfStoichiometricAfr = CursorUtil.getColumnIndexOrThrow(_cursor, "stoichiometricAfr");
          final int _cursorIndexOfCalibrationFactor = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationFactor");
          final int _cursorIndexOfTotalActualLitresSampled = CursorUtil.getColumnIndexOrThrow(_cursor, "totalActualLitresSampled");
          final int _cursorIndexOfTotalEstimatedLitresSampled = CursorUtil.getColumnIndexOrThrow(_cursor, "totalEstimatedLitresSampled");
          final int _cursorIndexOfFillUpCount = CursorUtil.getColumnIndexOrThrow(_cursor, "fillUpCount");
          final int _cursorIndexOfIsCalibrated = CursorUtil.getColumnIndexOrThrow(_cursor, "isCalibrated");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final CalibrationProfileEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final int _tmpVersion;
            _tmpVersion = _cursor.getInt(_cursorIndexOfVersion);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpCreatedAtMs;
            _tmpCreatedAtMs = _cursor.getLong(_cursorIndexOfCreatedAtMs);
            final double _tmpVolumetricEfficiencyBase;
            _tmpVolumetricEfficiencyBase = _cursor.getDouble(_cursorIndexOfVolumetricEfficiencyBase);
            final double _tmpPetrolDensityGPerL;
            _tmpPetrolDensityGPerL = _cursor.getDouble(_cursorIndexOfPetrolDensityGPerL);
            final double _tmpStoichiometricAfr;
            _tmpStoichiometricAfr = _cursor.getDouble(_cursorIndexOfStoichiometricAfr);
            final double _tmpCalibrationFactor;
            _tmpCalibrationFactor = _cursor.getDouble(_cursorIndexOfCalibrationFactor);
            final double _tmpTotalActualLitresSampled;
            _tmpTotalActualLitresSampled = _cursor.getDouble(_cursorIndexOfTotalActualLitresSampled);
            final double _tmpTotalEstimatedLitresSampled;
            _tmpTotalEstimatedLitresSampled = _cursor.getDouble(_cursorIndexOfTotalEstimatedLitresSampled);
            final int _tmpFillUpCount;
            _tmpFillUpCount = _cursor.getInt(_cursorIndexOfFillUpCount);
            final boolean _tmpIsCalibrated;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCalibrated);
            _tmpIsCalibrated = _tmp != 0;
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _result = new CalibrationProfileEntity(_tmpId,_tmpVersion,_tmpVehicleId,_tmpCreatedAtMs,_tmpVolumetricEfficiencyBase,_tmpPetrolDensityGPerL,_tmpStoichiometricAfr,_tmpCalibrationFactor,_tmpTotalActualLitresSampled,_tmpTotalEstimatedLitresSampled,_tmpFillUpCount,_tmpIsCalibrated,_tmpNotes);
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
  public Flow<List<FillUpRecordEntity>> observeFillUps() {
    final String _sql = "SELECT * FROM fill_up_records ORDER BY timestampMs DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"fill_up_records"}, new Callable<List<FillUpRecordEntity>>() {
      @Override
      @NonNull
      public List<FillUpRecordEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "timestampMs");
          final int _cursorIndexOfOdometerKm = CursorUtil.getColumnIndexOrThrow(_cursor, "odometerKm");
          final int _cursorIndexOfIsFullTank = CursorUtil.getColumnIndexOrThrow(_cursor, "isFullTank");
          final int _cursorIndexOfActualLitresPurchased = CursorUtil.getColumnIndexOrThrow(_cursor, "actualLitresPurchased");
          final int _cursorIndexOfObdEstimatedLitresSinceLastFull = CursorUtil.getColumnIndexOrThrow(_cursor, "obdEstimatedLitresSinceLastFull");
          final int _cursorIndexOfPricePerLitrePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerLitrePkr");
          final int _cursorIndexOfRatioActualToEstimated = CursorUtil.getColumnIndexOrThrow(_cursor, "ratioActualToEstimated");
          final int _cursorIndexOfIncludedInCalibration = CursorUtil.getColumnIndexOrThrow(_cursor, "includedInCalibration");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<FillUpRecordEntity> _result = new ArrayList<FillUpRecordEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FillUpRecordEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpTimestampMs;
            _tmpTimestampMs = _cursor.getLong(_cursorIndexOfTimestampMs);
            final double _tmpOdometerKm;
            _tmpOdometerKm = _cursor.getDouble(_cursorIndexOfOdometerKm);
            final boolean _tmpIsFullTank;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsFullTank);
            _tmpIsFullTank = _tmp != 0;
            final double _tmpActualLitresPurchased;
            _tmpActualLitresPurchased = _cursor.getDouble(_cursorIndexOfActualLitresPurchased);
            final double _tmpObdEstimatedLitresSinceLastFull;
            _tmpObdEstimatedLitresSinceLastFull = _cursor.getDouble(_cursorIndexOfObdEstimatedLitresSinceLastFull);
            final double _tmpPricePerLitrePkr;
            _tmpPricePerLitrePkr = _cursor.getDouble(_cursorIndexOfPricePerLitrePkr);
            final double _tmpRatioActualToEstimated;
            _tmpRatioActualToEstimated = _cursor.getDouble(_cursorIndexOfRatioActualToEstimated);
            final boolean _tmpIncludedInCalibration;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIncludedInCalibration);
            _tmpIncludedInCalibration = _tmp_1 != 0;
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _item = new FillUpRecordEntity(_tmpId,_tmpVehicleId,_tmpTimestampMs,_tmpOdometerKm,_tmpIsFullTank,_tmpActualLitresPurchased,_tmpObdEstimatedLitresSinceLastFull,_tmpPricePerLitrePkr,_tmpRatioActualToEstimated,_tmpIncludedInCalibration,_tmpNotes);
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
  public Object getAllFillUps(final Continuation<? super List<FillUpRecordEntity>> $completion) {
    final String _sql = "SELECT * FROM fill_up_records ORDER BY timestampMs DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<FillUpRecordEntity>>() {
      @Override
      @NonNull
      public List<FillUpRecordEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "timestampMs");
          final int _cursorIndexOfOdometerKm = CursorUtil.getColumnIndexOrThrow(_cursor, "odometerKm");
          final int _cursorIndexOfIsFullTank = CursorUtil.getColumnIndexOrThrow(_cursor, "isFullTank");
          final int _cursorIndexOfActualLitresPurchased = CursorUtil.getColumnIndexOrThrow(_cursor, "actualLitresPurchased");
          final int _cursorIndexOfObdEstimatedLitresSinceLastFull = CursorUtil.getColumnIndexOrThrow(_cursor, "obdEstimatedLitresSinceLastFull");
          final int _cursorIndexOfPricePerLitrePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerLitrePkr");
          final int _cursorIndexOfRatioActualToEstimated = CursorUtil.getColumnIndexOrThrow(_cursor, "ratioActualToEstimated");
          final int _cursorIndexOfIncludedInCalibration = CursorUtil.getColumnIndexOrThrow(_cursor, "includedInCalibration");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<FillUpRecordEntity> _result = new ArrayList<FillUpRecordEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FillUpRecordEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final long _tmpTimestampMs;
            _tmpTimestampMs = _cursor.getLong(_cursorIndexOfTimestampMs);
            final double _tmpOdometerKm;
            _tmpOdometerKm = _cursor.getDouble(_cursorIndexOfOdometerKm);
            final boolean _tmpIsFullTank;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsFullTank);
            _tmpIsFullTank = _tmp != 0;
            final double _tmpActualLitresPurchased;
            _tmpActualLitresPurchased = _cursor.getDouble(_cursorIndexOfActualLitresPurchased);
            final double _tmpObdEstimatedLitresSinceLastFull;
            _tmpObdEstimatedLitresSinceLastFull = _cursor.getDouble(_cursorIndexOfObdEstimatedLitresSinceLastFull);
            final double _tmpPricePerLitrePkr;
            _tmpPricePerLitrePkr = _cursor.getDouble(_cursorIndexOfPricePerLitrePkr);
            final double _tmpRatioActualToEstimated;
            _tmpRatioActualToEstimated = _cursor.getDouble(_cursorIndexOfRatioActualToEstimated);
            final boolean _tmpIncludedInCalibration;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIncludedInCalibration);
            _tmpIncludedInCalibration = _tmp_1 != 0;
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _item = new FillUpRecordEntity(_tmpId,_tmpVehicleId,_tmpTimestampMs,_tmpOdometerKm,_tmpIsFullTank,_tmpActualLitresPurchased,_tmpObdEstimatedLitresSinceLastFull,_tmpPricePerLitrePkr,_tmpRatioActualToEstimated,_tmpIncludedInCalibration,_tmpNotes);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
