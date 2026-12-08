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
import com.mirafuel.ledger.database.entity.DataQuality;
import com.mirafuel.ledger.database.entity.SensorReadingEntity;
import java.lang.Class;
import java.lang.Double;
import java.lang.Exception;
import java.lang.Integer;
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

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class SensorReadingDao_Impl implements SensorReadingDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<SensorReadingEntity> __insertionAdapterOfSensorReadingEntity;

  private final MiraConverters __miraConverters = new MiraConverters();

  public SensorReadingDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfSensorReadingEntity = new EntityInsertionAdapter<SensorReadingEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `sensor_readings` (`id`,`tripId`,`timestampMs`,`pid`,`rawResponse`,`parsedValue`,`unit`,`dataQuality`,`sourceEcuAddress`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SensorReadingEntity entity) {
        statement.bindLong(1, entity.getId());
        if (entity.getTripId() == null) {
          statement.bindNull(2);
        } else {
          statement.bindLong(2, entity.getTripId());
        }
        statement.bindLong(3, entity.getTimestampMs());
        statement.bindString(4, entity.getPid());
        statement.bindString(5, entity.getRawResponse());
        if (entity.getParsedValue() == null) {
          statement.bindNull(6);
        } else {
          statement.bindDouble(6, entity.getParsedValue());
        }
        statement.bindString(7, entity.getUnit());
        final String _tmp = __miraConverters.fromDataQuality(entity.getDataQuality());
        statement.bindString(8, _tmp);
        statement.bindString(9, entity.getSourceEcuAddress());
      }
    };
  }

  @Override
  public Object insert(final SensorReadingEntity reading,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfSensorReadingEntity.insertAndReturnId(reading);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<SensorReadingEntity> readings,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfSensorReadingEntity.insert(readings);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object getReadingsForTrip(final long tripId,
      final Continuation<? super List<SensorReadingEntity>> $completion) {
    final String _sql = "SELECT * FROM sensor_readings WHERE tripId = ? ORDER BY timestampMs ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tripId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<SensorReadingEntity>>() {
      @Override
      @NonNull
      public List<SensorReadingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTripId = CursorUtil.getColumnIndexOrThrow(_cursor, "tripId");
          final int _cursorIndexOfTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "timestampMs");
          final int _cursorIndexOfPid = CursorUtil.getColumnIndexOrThrow(_cursor, "pid");
          final int _cursorIndexOfRawResponse = CursorUtil.getColumnIndexOrThrow(_cursor, "rawResponse");
          final int _cursorIndexOfParsedValue = CursorUtil.getColumnIndexOrThrow(_cursor, "parsedValue");
          final int _cursorIndexOfUnit = CursorUtil.getColumnIndexOrThrow(_cursor, "unit");
          final int _cursorIndexOfDataQuality = CursorUtil.getColumnIndexOrThrow(_cursor, "dataQuality");
          final int _cursorIndexOfSourceEcuAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceEcuAddress");
          final List<SensorReadingEntity> _result = new ArrayList<SensorReadingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SensorReadingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final Long _tmpTripId;
            if (_cursor.isNull(_cursorIndexOfTripId)) {
              _tmpTripId = null;
            } else {
              _tmpTripId = _cursor.getLong(_cursorIndexOfTripId);
            }
            final long _tmpTimestampMs;
            _tmpTimestampMs = _cursor.getLong(_cursorIndexOfTimestampMs);
            final String _tmpPid;
            _tmpPid = _cursor.getString(_cursorIndexOfPid);
            final String _tmpRawResponse;
            _tmpRawResponse = _cursor.getString(_cursorIndexOfRawResponse);
            final Double _tmpParsedValue;
            if (_cursor.isNull(_cursorIndexOfParsedValue)) {
              _tmpParsedValue = null;
            } else {
              _tmpParsedValue = _cursor.getDouble(_cursorIndexOfParsedValue);
            }
            final String _tmpUnit;
            _tmpUnit = _cursor.getString(_cursorIndexOfUnit);
            final DataQuality _tmpDataQuality;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfDataQuality);
            _tmpDataQuality = __miraConverters.toDataQuality(_tmp);
            final String _tmpSourceEcuAddress;
            _tmpSourceEcuAddress = _cursor.getString(_cursorIndexOfSourceEcuAddress);
            _item = new SensorReadingEntity(_tmpId,_tmpTripId,_tmpTimestampMs,_tmpPid,_tmpRawResponse,_tmpParsedValue,_tmpUnit,_tmpDataQuality,_tmpSourceEcuAddress);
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
  public Object countForTrip(final long tripId, final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM sensor_readings WHERE tripId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tripId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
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
