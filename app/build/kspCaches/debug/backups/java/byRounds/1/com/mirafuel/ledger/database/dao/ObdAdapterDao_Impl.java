package com.mirafuel.ledger.database.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.mirafuel.ledger.database.MiraConverters;
import com.mirafuel.ledger.database.entity.BluetoothTransportType;
import com.mirafuel.ledger.database.entity.OBDAdapterEntity;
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
public final class ObdAdapterDao_Impl implements ObdAdapterDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<OBDAdapterEntity> __insertionAdapterOfOBDAdapterEntity;

  private final MiraConverters __miraConverters = new MiraConverters();

  private final SharedSQLiteStatement __preparedStmtOfClearDefault;

  public ObdAdapterDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfOBDAdapterEntity = new EntityInsertionAdapter<OBDAdapterEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `obd_adapters` (`id`,`name`,`macAddress`,`transportType`,`detectedProtocol`,`ecuResponseAddress`,`timeoutMs`,`retryCount`,`lastConnectedAtMs`,`isDefault`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final OBDAdapterEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getMacAddress());
        final String _tmp = __miraConverters.fromTransportType(entity.getTransportType());
        statement.bindString(4, _tmp);
        if (entity.getDetectedProtocol() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getDetectedProtocol());
        }
        statement.bindString(6, entity.getEcuResponseAddress());
        statement.bindLong(7, entity.getTimeoutMs());
        statement.bindLong(8, entity.getRetryCount());
        if (entity.getLastConnectedAtMs() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getLastConnectedAtMs());
        }
        final int _tmp_1 = entity.isDefault() ? 1 : 0;
        statement.bindLong(10, _tmp_1);
      }
    };
    this.__preparedStmtOfClearDefault = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE obd_adapters SET isDefault = 0";
        return _query;
      }
    };
  }

  @Override
  public Object insertOrUpdate(final OBDAdapterEntity adapter,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfOBDAdapterEntity.insertAndReturnId(adapter);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object clearDefault(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfClearDefault.acquire();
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
          __preparedStmtOfClearDefault.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<OBDAdapterEntity>> observeAll() {
    final String _sql = "SELECT * FROM obd_adapters ORDER BY lastConnectedAtMs DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"obd_adapters"}, new Callable<List<OBDAdapterEntity>>() {
      @Override
      @NonNull
      public List<OBDAdapterEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfMacAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "macAddress");
          final int _cursorIndexOfTransportType = CursorUtil.getColumnIndexOrThrow(_cursor, "transportType");
          final int _cursorIndexOfDetectedProtocol = CursorUtil.getColumnIndexOrThrow(_cursor, "detectedProtocol");
          final int _cursorIndexOfEcuResponseAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "ecuResponseAddress");
          final int _cursorIndexOfTimeoutMs = CursorUtil.getColumnIndexOrThrow(_cursor, "timeoutMs");
          final int _cursorIndexOfRetryCount = CursorUtil.getColumnIndexOrThrow(_cursor, "retryCount");
          final int _cursorIndexOfLastConnectedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "lastConnectedAtMs");
          final int _cursorIndexOfIsDefault = CursorUtil.getColumnIndexOrThrow(_cursor, "isDefault");
          final List<OBDAdapterEntity> _result = new ArrayList<OBDAdapterEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final OBDAdapterEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpMacAddress;
            _tmpMacAddress = _cursor.getString(_cursorIndexOfMacAddress);
            final BluetoothTransportType _tmpTransportType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfTransportType);
            _tmpTransportType = __miraConverters.toTransportType(_tmp);
            final String _tmpDetectedProtocol;
            if (_cursor.isNull(_cursorIndexOfDetectedProtocol)) {
              _tmpDetectedProtocol = null;
            } else {
              _tmpDetectedProtocol = _cursor.getString(_cursorIndexOfDetectedProtocol);
            }
            final String _tmpEcuResponseAddress;
            _tmpEcuResponseAddress = _cursor.getString(_cursorIndexOfEcuResponseAddress);
            final int _tmpTimeoutMs;
            _tmpTimeoutMs = _cursor.getInt(_cursorIndexOfTimeoutMs);
            final int _tmpRetryCount;
            _tmpRetryCount = _cursor.getInt(_cursorIndexOfRetryCount);
            final Long _tmpLastConnectedAtMs;
            if (_cursor.isNull(_cursorIndexOfLastConnectedAtMs)) {
              _tmpLastConnectedAtMs = null;
            } else {
              _tmpLastConnectedAtMs = _cursor.getLong(_cursorIndexOfLastConnectedAtMs);
            }
            final boolean _tmpIsDefault;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsDefault);
            _tmpIsDefault = _tmp_1 != 0;
            _item = new OBDAdapterEntity(_tmpId,_tmpName,_tmpMacAddress,_tmpTransportType,_tmpDetectedProtocol,_tmpEcuResponseAddress,_tmpTimeoutMs,_tmpRetryCount,_tmpLastConnectedAtMs,_tmpIsDefault);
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
  public Object getDefaultAdapter(final Continuation<? super OBDAdapterEntity> $completion) {
    final String _sql = "SELECT * FROM obd_adapters WHERE isDefault = 1 LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<OBDAdapterEntity>() {
      @Override
      @Nullable
      public OBDAdapterEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfMacAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "macAddress");
          final int _cursorIndexOfTransportType = CursorUtil.getColumnIndexOrThrow(_cursor, "transportType");
          final int _cursorIndexOfDetectedProtocol = CursorUtil.getColumnIndexOrThrow(_cursor, "detectedProtocol");
          final int _cursorIndexOfEcuResponseAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "ecuResponseAddress");
          final int _cursorIndexOfTimeoutMs = CursorUtil.getColumnIndexOrThrow(_cursor, "timeoutMs");
          final int _cursorIndexOfRetryCount = CursorUtil.getColumnIndexOrThrow(_cursor, "retryCount");
          final int _cursorIndexOfLastConnectedAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "lastConnectedAtMs");
          final int _cursorIndexOfIsDefault = CursorUtil.getColumnIndexOrThrow(_cursor, "isDefault");
          final OBDAdapterEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpMacAddress;
            _tmpMacAddress = _cursor.getString(_cursorIndexOfMacAddress);
            final BluetoothTransportType _tmpTransportType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfTransportType);
            _tmpTransportType = __miraConverters.toTransportType(_tmp);
            final String _tmpDetectedProtocol;
            if (_cursor.isNull(_cursorIndexOfDetectedProtocol)) {
              _tmpDetectedProtocol = null;
            } else {
              _tmpDetectedProtocol = _cursor.getString(_cursorIndexOfDetectedProtocol);
            }
            final String _tmpEcuResponseAddress;
            _tmpEcuResponseAddress = _cursor.getString(_cursorIndexOfEcuResponseAddress);
            final int _tmpTimeoutMs;
            _tmpTimeoutMs = _cursor.getInt(_cursorIndexOfTimeoutMs);
            final int _tmpRetryCount;
            _tmpRetryCount = _cursor.getInt(_cursorIndexOfRetryCount);
            final Long _tmpLastConnectedAtMs;
            if (_cursor.isNull(_cursorIndexOfLastConnectedAtMs)) {
              _tmpLastConnectedAtMs = null;
            } else {
              _tmpLastConnectedAtMs = _cursor.getLong(_cursorIndexOfLastConnectedAtMs);
            }
            final boolean _tmpIsDefault;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsDefault);
            _tmpIsDefault = _tmp_1 != 0;
            _result = new OBDAdapterEntity(_tmpId,_tmpName,_tmpMacAddress,_tmpTransportType,_tmpDetectedProtocol,_tmpEcuResponseAddress,_tmpTimeoutMs,_tmpRetryCount,_tmpLastConnectedAtMs,_tmpIsDefault);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
