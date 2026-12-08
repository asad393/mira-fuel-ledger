package com.mirafuel.ledger.database.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.mirafuel.ledger.database.entity.FuelPriceEntity;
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
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class FuelPriceDao_Impl implements FuelPriceDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<FuelPriceEntity> __insertionAdapterOfFuelPriceEntity;

  public FuelPriceDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfFuelPriceEntity = new EntityInsertionAdapter<FuelPriceEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `fuel_prices` (`id`,`pricePerLitrePkr`,`effectiveFromMs`,`note`) VALUES (nullif(?, 0),?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FuelPriceEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindDouble(2, entity.getPricePerLitrePkr());
        statement.bindLong(3, entity.getEffectiveFromMs());
        if (entity.getNote() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getNote());
        }
      }
    };
  }

  @Override
  public Object insert(final FuelPriceEntity price, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfFuelPriceEntity.insertAndReturnId(price);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<FuelPriceEntity> observeLatestPrice() {
    final String _sql = "SELECT * FROM fuel_prices ORDER BY effectiveFromMs DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"fuel_prices"}, new Callable<FuelPriceEntity>() {
      @Override
      @Nullable
      public FuelPriceEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfPricePerLitrePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerLitrePkr");
          final int _cursorIndexOfEffectiveFromMs = CursorUtil.getColumnIndexOrThrow(_cursor, "effectiveFromMs");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final FuelPriceEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final double _tmpPricePerLitrePkr;
            _tmpPricePerLitrePkr = _cursor.getDouble(_cursorIndexOfPricePerLitrePkr);
            final long _tmpEffectiveFromMs;
            _tmpEffectiveFromMs = _cursor.getLong(_cursorIndexOfEffectiveFromMs);
            final String _tmpNote;
            if (_cursor.isNull(_cursorIndexOfNote)) {
              _tmpNote = null;
            } else {
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
            }
            _result = new FuelPriceEntity(_tmpId,_tmpPricePerLitrePkr,_tmpEffectiveFromMs,_tmpNote);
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
  public Object getLatestPrice(final Continuation<? super FuelPriceEntity> $completion) {
    final String _sql = "SELECT * FROM fuel_prices ORDER BY effectiveFromMs DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<FuelPriceEntity>() {
      @Override
      @Nullable
      public FuelPriceEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfPricePerLitrePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerLitrePkr");
          final int _cursorIndexOfEffectiveFromMs = CursorUtil.getColumnIndexOrThrow(_cursor, "effectiveFromMs");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final FuelPriceEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final double _tmpPricePerLitrePkr;
            _tmpPricePerLitrePkr = _cursor.getDouble(_cursorIndexOfPricePerLitrePkr);
            final long _tmpEffectiveFromMs;
            _tmpEffectiveFromMs = _cursor.getLong(_cursorIndexOfEffectiveFromMs);
            final String _tmpNote;
            if (_cursor.isNull(_cursorIndexOfNote)) {
              _tmpNote = null;
            } else {
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
            }
            _result = new FuelPriceEntity(_tmpId,_tmpPricePerLitrePkr,_tmpEffectiveFromMs,_tmpNote);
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
  public Flow<List<FuelPriceEntity>> observeHistory() {
    final String _sql = "SELECT * FROM fuel_prices ORDER BY effectiveFromMs DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"fuel_prices"}, new Callable<List<FuelPriceEntity>>() {
      @Override
      @NonNull
      public List<FuelPriceEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfPricePerLitrePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerLitrePkr");
          final int _cursorIndexOfEffectiveFromMs = CursorUtil.getColumnIndexOrThrow(_cursor, "effectiveFromMs");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final List<FuelPriceEntity> _result = new ArrayList<FuelPriceEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FuelPriceEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final double _tmpPricePerLitrePkr;
            _tmpPricePerLitrePkr = _cursor.getDouble(_cursorIndexOfPricePerLitrePkr);
            final long _tmpEffectiveFromMs;
            _tmpEffectiveFromMs = _cursor.getLong(_cursorIndexOfEffectiveFromMs);
            final String _tmpNote;
            if (_cursor.isNull(_cursorIndexOfNote)) {
              _tmpNote = null;
            } else {
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
            }
            _item = new FuelPriceEntity(_tmpId,_tmpPricePerLitrePkr,_tmpEffectiveFromMs,_tmpNote);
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
