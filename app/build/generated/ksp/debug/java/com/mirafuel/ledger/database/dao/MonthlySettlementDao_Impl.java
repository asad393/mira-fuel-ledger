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
import com.mirafuel.ledger.database.entity.MonthlySettlementEntity;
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
public final class MonthlySettlementDao_Impl implements MonthlySettlementDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<MonthlySettlementEntity> __insertionAdapterOfMonthlySettlementEntity;

  public MonthlySettlementDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfMonthlySettlementEntity = new EntityInsertionAdapter<MonthlySettlementEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `monthly_settlements` (`id`,`year`,`month`,`totalOfficeLitres`,`totalOfficeExpensePkr`,`friendSharePkr`,`ownerSharePkr`,`totalPersonalLitres`,`totalPersonalExpensePkr`,`amountPaidByFriendPkr`,`isSettled`,`settledAtMs`,`notes`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final MonthlySettlementEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getYear());
        statement.bindLong(3, entity.getMonth());
        statement.bindDouble(4, entity.getTotalOfficeLitres());
        statement.bindDouble(5, entity.getTotalOfficeExpensePkr());
        statement.bindDouble(6, entity.getFriendSharePkr());
        statement.bindDouble(7, entity.getOwnerSharePkr());
        statement.bindDouble(8, entity.getTotalPersonalLitres());
        statement.bindDouble(9, entity.getTotalPersonalExpensePkr());
        statement.bindDouble(10, entity.getAmountPaidByFriendPkr());
        final int _tmp = entity.isSettled() ? 1 : 0;
        statement.bindLong(11, _tmp);
        if (entity.getSettledAtMs() == null) {
          statement.bindNull(12);
        } else {
          statement.bindLong(12, entity.getSettledAtMs());
        }
        if (entity.getNotes() == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.getNotes());
        }
      }
    };
  }

  @Override
  public Object upsert(final MonthlySettlementEntity settlement,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfMonthlySettlementEntity.insertAndReturnId(settlement);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<MonthlySettlementEntity>> observeAll() {
    final String _sql = "SELECT * FROM monthly_settlements ORDER BY year DESC, month DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"monthly_settlements"}, new Callable<List<MonthlySettlementEntity>>() {
      @Override
      @NonNull
      public List<MonthlySettlementEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfYear = CursorUtil.getColumnIndexOrThrow(_cursor, "year");
          final int _cursorIndexOfMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "month");
          final int _cursorIndexOfTotalOfficeLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "totalOfficeLitres");
          final int _cursorIndexOfTotalOfficeExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "totalOfficeExpensePkr");
          final int _cursorIndexOfFriendSharePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "friendSharePkr");
          final int _cursorIndexOfOwnerSharePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerSharePkr");
          final int _cursorIndexOfTotalPersonalLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "totalPersonalLitres");
          final int _cursorIndexOfTotalPersonalExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "totalPersonalExpensePkr");
          final int _cursorIndexOfAmountPaidByFriendPkr = CursorUtil.getColumnIndexOrThrow(_cursor, "amountPaidByFriendPkr");
          final int _cursorIndexOfIsSettled = CursorUtil.getColumnIndexOrThrow(_cursor, "isSettled");
          final int _cursorIndexOfSettledAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "settledAtMs");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<MonthlySettlementEntity> _result = new ArrayList<MonthlySettlementEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final MonthlySettlementEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final int _tmpYear;
            _tmpYear = _cursor.getInt(_cursorIndexOfYear);
            final int _tmpMonth;
            _tmpMonth = _cursor.getInt(_cursorIndexOfMonth);
            final double _tmpTotalOfficeLitres;
            _tmpTotalOfficeLitres = _cursor.getDouble(_cursorIndexOfTotalOfficeLitres);
            final double _tmpTotalOfficeExpensePkr;
            _tmpTotalOfficeExpensePkr = _cursor.getDouble(_cursorIndexOfTotalOfficeExpensePkr);
            final double _tmpFriendSharePkr;
            _tmpFriendSharePkr = _cursor.getDouble(_cursorIndexOfFriendSharePkr);
            final double _tmpOwnerSharePkr;
            _tmpOwnerSharePkr = _cursor.getDouble(_cursorIndexOfOwnerSharePkr);
            final double _tmpTotalPersonalLitres;
            _tmpTotalPersonalLitres = _cursor.getDouble(_cursorIndexOfTotalPersonalLitres);
            final double _tmpTotalPersonalExpensePkr;
            _tmpTotalPersonalExpensePkr = _cursor.getDouble(_cursorIndexOfTotalPersonalExpensePkr);
            final double _tmpAmountPaidByFriendPkr;
            _tmpAmountPaidByFriendPkr = _cursor.getDouble(_cursorIndexOfAmountPaidByFriendPkr);
            final boolean _tmpIsSettled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSettled);
            _tmpIsSettled = _tmp != 0;
            final Long _tmpSettledAtMs;
            if (_cursor.isNull(_cursorIndexOfSettledAtMs)) {
              _tmpSettledAtMs = null;
            } else {
              _tmpSettledAtMs = _cursor.getLong(_cursorIndexOfSettledAtMs);
            }
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _item = new MonthlySettlementEntity(_tmpId,_tmpYear,_tmpMonth,_tmpTotalOfficeLitres,_tmpTotalOfficeExpensePkr,_tmpFriendSharePkr,_tmpOwnerSharePkr,_tmpTotalPersonalLitres,_tmpTotalPersonalExpensePkr,_tmpAmountPaidByFriendPkr,_tmpIsSettled,_tmpSettledAtMs,_tmpNotes);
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
  public Object getForMonth(final int year, final int month,
      final Continuation<? super MonthlySettlementEntity> $completion) {
    final String _sql = "SELECT * FROM monthly_settlements WHERE year = ? AND month = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, year);
    _argIndex = 2;
    _statement.bindLong(_argIndex, month);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<MonthlySettlementEntity>() {
      @Override
      @Nullable
      public MonthlySettlementEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfYear = CursorUtil.getColumnIndexOrThrow(_cursor, "year");
          final int _cursorIndexOfMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "month");
          final int _cursorIndexOfTotalOfficeLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "totalOfficeLitres");
          final int _cursorIndexOfTotalOfficeExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "totalOfficeExpensePkr");
          final int _cursorIndexOfFriendSharePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "friendSharePkr");
          final int _cursorIndexOfOwnerSharePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerSharePkr");
          final int _cursorIndexOfTotalPersonalLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "totalPersonalLitres");
          final int _cursorIndexOfTotalPersonalExpensePkr = CursorUtil.getColumnIndexOrThrow(_cursor, "totalPersonalExpensePkr");
          final int _cursorIndexOfAmountPaidByFriendPkr = CursorUtil.getColumnIndexOrThrow(_cursor, "amountPaidByFriendPkr");
          final int _cursorIndexOfIsSettled = CursorUtil.getColumnIndexOrThrow(_cursor, "isSettled");
          final int _cursorIndexOfSettledAtMs = CursorUtil.getColumnIndexOrThrow(_cursor, "settledAtMs");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final MonthlySettlementEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final int _tmpYear;
            _tmpYear = _cursor.getInt(_cursorIndexOfYear);
            final int _tmpMonth;
            _tmpMonth = _cursor.getInt(_cursorIndexOfMonth);
            final double _tmpTotalOfficeLitres;
            _tmpTotalOfficeLitres = _cursor.getDouble(_cursorIndexOfTotalOfficeLitres);
            final double _tmpTotalOfficeExpensePkr;
            _tmpTotalOfficeExpensePkr = _cursor.getDouble(_cursorIndexOfTotalOfficeExpensePkr);
            final double _tmpFriendSharePkr;
            _tmpFriendSharePkr = _cursor.getDouble(_cursorIndexOfFriendSharePkr);
            final double _tmpOwnerSharePkr;
            _tmpOwnerSharePkr = _cursor.getDouble(_cursorIndexOfOwnerSharePkr);
            final double _tmpTotalPersonalLitres;
            _tmpTotalPersonalLitres = _cursor.getDouble(_cursorIndexOfTotalPersonalLitres);
            final double _tmpTotalPersonalExpensePkr;
            _tmpTotalPersonalExpensePkr = _cursor.getDouble(_cursorIndexOfTotalPersonalExpensePkr);
            final double _tmpAmountPaidByFriendPkr;
            _tmpAmountPaidByFriendPkr = _cursor.getDouble(_cursorIndexOfAmountPaidByFriendPkr);
            final boolean _tmpIsSettled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSettled);
            _tmpIsSettled = _tmp != 0;
            final Long _tmpSettledAtMs;
            if (_cursor.isNull(_cursorIndexOfSettledAtMs)) {
              _tmpSettledAtMs = null;
            } else {
              _tmpSettledAtMs = _cursor.getLong(_cursorIndexOfSettledAtMs);
            }
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            _result = new MonthlySettlementEntity(_tmpId,_tmpYear,_tmpMonth,_tmpTotalOfficeLitres,_tmpTotalOfficeExpensePkr,_tmpFriendSharePkr,_tmpOwnerSharePkr,_tmpTotalPersonalLitres,_tmpTotalPersonalExpensePkr,_tmpAmountPaidByFriendPkr,_tmpIsSettled,_tmpSettledAtMs,_tmpNotes);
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
