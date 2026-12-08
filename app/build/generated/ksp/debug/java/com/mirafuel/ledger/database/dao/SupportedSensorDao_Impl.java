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
import com.mirafuel.ledger.database.entity.SensorAvailabilityStatus;
import com.mirafuel.ledger.database.entity.SupportedSensorEntity;
import java.lang.Class;
import java.lang.Exception;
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
public final class SupportedSensorDao_Impl implements SupportedSensorDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<SupportedSensorEntity> __insertionAdapterOfSupportedSensorEntity;

  private final MiraConverters __miraConverters = new MiraConverters();

  public SupportedSensorDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfSupportedSensorEntity = new EntityInsertionAdapter<SupportedSensorEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `supported_sensors` (`vehicleId`,`pid`,`name`,`unit`,`status`,`lastTestedAtMs`,`ecuSourceAddress`) VALUES (?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SupportedSensorEntity entity) {
        statement.bindLong(1, entity.getVehicleId());
        statement.bindString(2, entity.getPid());
        statement.bindString(3, entity.getName());
        statement.bindString(4, entity.getUnit());
        final String _tmp = __miraConverters.fromSensorStatus(entity.getStatus());
        statement.bindString(5, _tmp);
        statement.bindLong(6, entity.getLastTestedAtMs());
        statement.bindString(7, entity.getEcuSourceAddress());
      }
    };
  }

  @Override
  public Object upsertAll(final List<SupportedSensorEntity> sensors,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfSupportedSensorEntity.insert(sensors);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object upsert(final SupportedSensorEntity sensor,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfSupportedSensorEntity.insert(sensor);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<SupportedSensorEntity>> observeForVehicle(final long vehicleId) {
    final String _sql = "SELECT * FROM supported_sensors WHERE vehicleId = ? ORDER BY pid ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, vehicleId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"supported_sensors"}, new Callable<List<SupportedSensorEntity>>() {
      @Override
      @NonNull
      public List<SupportedSensorEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfPid = CursorUtil.getColumnIndexOrThrow(_cursor, "pid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfUnit = CursorUtil.getColumnIndexOrThrow(_cursor, "unit");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfLastTestedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "lastTestedAtMs");
          final int _cursorIndexOfEcuSourceAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "ecuSourceAddress");
          final List<SupportedSensorEntity> _result = new ArrayList<SupportedSensorEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SupportedSensorEntity _item;
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final String _tmpPid;
            _tmpPid = _cursor.getString(_cursorIndexOfPid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpUnit;
            _tmpUnit = _cursor.getString(_cursorIndexOfUnit);
            final SensorAvailabilityStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __miraConverters.toSensorStatus(_tmp);
            final long _tmpLastTestedAtMs;
            _tmpLastTestedAtMs = _cursor.getLong(_cursorIndexOfLastTestedAtMs);
            final String _tmpEcuSourceAddress;
            _tmpEcuSourceAddress = _cursor.getString(_cursorIndexOfEcuSourceAddress);
            _item = new SupportedSensorEntity(_tmpVehicleId,_tmpPid,_tmpName,_tmpUnit,_tmpStatus,_tmpLastTestedAtMs,_tmpEcuSourceAddress);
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
  public Object getForVehicle(final long vehicleId,
      final Continuation<? super List<SupportedSensorEntity>> $completion) {
    final String _sql = "SELECT * FROM supported_sensors WHERE vehicleId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, vehicleId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<SupportedSensorEntity>>() {
      @Override
      @NonNull
      public List<SupportedSensorEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfVehicleId = CursorUtil.getColumnIndexOrThrow(_cursor, "vehicleId");
          final int _cursorIndexOfPid = CursorUtil.getColumnIndexOrThrow(_cursor, "pid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfUnit = CursorUtil.getColumnIndexOrThrow(_cursor, "unit");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfLastTestedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "lastTestedAtMs");
          final int _cursorIndexOfEcuSourceAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "ecuSourceAddress");
          final List<SupportedSensorEntity> _result = new ArrayList<SupportedSensorEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SupportedSensorEntity _item;
            final long _tmpVehicleId;
            _tmpVehicleId = _cursor.getLong(_cursorIndexOfVehicleId);
            final String _tmpPid;
            _tmpPid = _cursor.getString(_cursorIndexOfPid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpUnit;
            _tmpUnit = _cursor.getString(_cursorIndexOfUnit);
            final SensorAvailabilityStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __miraConverters.toSensorStatus(_tmp);
            final long _tmpLastTestedAtMs;
            _tmpLastTestedAtMs = _cursor.getLong(_cursorIndexOfLastTestedAtMs);
            final String _tmpEcuSourceAddress;
            _tmpEcuSourceAddress = _cursor.getString(_cursorIndexOfEcuSourceAddress);
            _item = new SupportedSensorEntity(_tmpVehicleId,_tmpPid,_tmpName,_tmpUnit,_tmpStatus,_tmpLastTestedAtMs,_tmpEcuSourceAddress);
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
