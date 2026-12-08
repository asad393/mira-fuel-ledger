package com.mirafuel.ledger.database.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.mirafuel.ledger.database.MiraConverters;
import com.mirafuel.ledger.database.entity.ConfidenceLevel;
import com.mirafuel.ledger.database.entity.FuelCalculationEntity;
import com.mirafuel.ledger.database.entity.FuelCalculationMethod;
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
import kotlin.coroutines.Continuation;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class FuelCalculationDao_Impl implements FuelCalculationDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<FuelCalculationEntity> __insertionAdapterOfFuelCalculationEntity;

  private final MiraConverters __miraConverters = new MiraConverters();

  public FuelCalculationDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfFuelCalculationEntity = new EntityInsertionAdapter<FuelCalculationEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `fuel_calculations` (`id`,`tripId`,`timestampMs`,`deltaSeconds`,`methodUsed`,`instantaneousFuelRateLph`,`fuelConsumedLitres`,`calibrationFactorApplied`,`confidenceLevel`,`detailsJson`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FuelCalculationEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getTripId());
        statement.bindLong(3, entity.getTimestampMs());
        statement.bindDouble(4, entity.getDeltaSeconds());
        final String _tmp = __miraConverters.fromCalcMethod(entity.getMethodUsed());
        statement.bindString(5, _tmp);
        statement.bindDouble(6, entity.getInstantaneousFuelRateLph());
        statement.bindDouble(7, entity.getFuelConsumedLitres());
        statement.bindDouble(8, entity.getCalibrationFactorApplied());
        final String _tmp_1 = __miraConverters.fromConfidence(entity.getConfidenceLevel());
        statement.bindString(9, _tmp_1);
        if (entity.getDetailsJson() == null) {
          statement.bindNull(10);
        } else {
          statement.bindString(10, entity.getDetailsJson());
        }
      }
    };
  }

  @Override
  public Object insert(final FuelCalculationEntity calc,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfFuelCalculationEntity.insertAndReturnId(calc);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object getForTrip(final long tripId,
      final Continuation<? super List<FuelCalculationEntity>> $completion) {
    final String _sql = "SELECT * FROM fuel_calculations WHERE tripId = ? ORDER BY timestampMs ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tripId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<FuelCalculationEntity>>() {
      @Override
      @NonNull
      public List<FuelCalculationEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTripId = CursorUtil.getColumnIndexOrThrow(_cursor, "tripId");
          final int _cursorIndexOfTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "timestampMs");
          final int _cursorIndexOfDeltaSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "deltaSeconds");
          final int _cursorIndexOfMethodUsed = CursorUtil.getColumnIndexOrThrow(_cursor, "methodUsed");
          final int _cursorIndexOfInstantaneousFuelRateLph = CursorUtil.getColumnIndexOrThrow(_cursor, "instantaneousFuelRateLph");
          final int _cursorIndexOfFuelConsumedLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelConsumedLitres");
          final int _cursorIndexOfCalibrationFactorApplied = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationFactorApplied");
          final int _cursorIndexOfConfidenceLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "confidenceLevel");
          final int _cursorIndexOfDetailsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "detailsJson");
          final List<FuelCalculationEntity> _result = new ArrayList<FuelCalculationEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FuelCalculationEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpTripId;
            _tmpTripId = _cursor.getLong(_cursorIndexOfTripId);
            final long _tmpTimestampMs;
            _tmpTimestampMs = _cursor.getLong(_cursorIndexOfTimestampMs);
            final double _tmpDeltaSeconds;
            _tmpDeltaSeconds = _cursor.getDouble(_cursorIndexOfDeltaSeconds);
            final FuelCalculationMethod _tmpMethodUsed;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfMethodUsed);
            _tmpMethodUsed = __miraConverters.toCalcMethod(_tmp);
            final double _tmpInstantaneousFuelRateLph;
            _tmpInstantaneousFuelRateLph = _cursor.getDouble(_cursorIndexOfInstantaneousFuelRateLph);
            final double _tmpFuelConsumedLitres;
            _tmpFuelConsumedLitres = _cursor.getDouble(_cursorIndexOfFuelConsumedLitres);
            final double _tmpCalibrationFactorApplied;
            _tmpCalibrationFactorApplied = _cursor.getDouble(_cursorIndexOfCalibrationFactorApplied);
            final ConfidenceLevel _tmpConfidenceLevel;
            final String _tmp_1;
            _tmp_1 = _cursor.getString(_cursorIndexOfConfidenceLevel);
            _tmpConfidenceLevel = __miraConverters.toConfidence(_tmp_1);
            final String _tmpDetailsJson;
            if (_cursor.isNull(_cursorIndexOfDetailsJson)) {
              _tmpDetailsJson = null;
            } else {
              _tmpDetailsJson = _cursor.getString(_cursorIndexOfDetailsJson);
            }
            _item = new FuelCalculationEntity(_tmpId,_tmpTripId,_tmpTimestampMs,_tmpDeltaSeconds,_tmpMethodUsed,_tmpInstantaneousFuelRateLph,_tmpFuelConsumedLitres,_tmpCalibrationFactorApplied,_tmpConfidenceLevel,_tmpDetailsJson);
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
