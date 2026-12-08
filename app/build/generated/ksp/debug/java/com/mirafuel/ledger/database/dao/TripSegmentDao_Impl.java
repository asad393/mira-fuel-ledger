package com.mirafuel.ledger.database.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.mirafuel.ledger.database.MiraConverters;
import com.mirafuel.ledger.database.entity.SegmentType;
import com.mirafuel.ledger.database.entity.TripSegmentEntity;
import java.lang.Class;
import java.lang.Double;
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
public final class TripSegmentDao_Impl implements TripSegmentDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<TripSegmentEntity> __insertionAdapterOfTripSegmentEntity;

  private final MiraConverters __miraConverters = new MiraConverters();

  private final EntityDeletionOrUpdateAdapter<TripSegmentEntity> __updateAdapterOfTripSegmentEntity;

  public TripSegmentDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfTripSegmentEntity = new EntityInsertionAdapter<TripSegmentEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `trip_segments` (`id`,`tripId`,`startTimestampMs`,`endTimestampMs`,`segmentType`,`distanceKm`,`fuelLitres`,`avgRpm`,`avgSpeedKmh`,`startLat`,`startLon`,`endLat`,`endLon`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TripSegmentEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getTripId());
        statement.bindLong(3, entity.getStartTimestampMs());
        if (entity.getEndTimestampMs() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getEndTimestampMs());
        }
        final String _tmp = __miraConverters.fromSegmentType(entity.getSegmentType());
        statement.bindString(5, _tmp);
        statement.bindDouble(6, entity.getDistanceKm());
        statement.bindDouble(7, entity.getFuelLitres());
        if (entity.getAvgRpm() == null) {
          statement.bindNull(8);
        } else {
          statement.bindDouble(8, entity.getAvgRpm());
        }
        if (entity.getAvgSpeedKmh() == null) {
          statement.bindNull(9);
        } else {
          statement.bindDouble(9, entity.getAvgSpeedKmh());
        }
        if (entity.getStartLat() == null) {
          statement.bindNull(10);
        } else {
          statement.bindDouble(10, entity.getStartLat());
        }
        if (entity.getStartLon() == null) {
          statement.bindNull(11);
        } else {
          statement.bindDouble(11, entity.getStartLon());
        }
        if (entity.getEndLat() == null) {
          statement.bindNull(12);
        } else {
          statement.bindDouble(12, entity.getEndLat());
        }
        if (entity.getEndLon() == null) {
          statement.bindNull(13);
        } else {
          statement.bindDouble(13, entity.getEndLon());
        }
      }
    };
    this.__updateAdapterOfTripSegmentEntity = new EntityDeletionOrUpdateAdapter<TripSegmentEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `trip_segments` SET `id` = ?,`tripId` = ?,`startTimestampMs` = ?,`endTimestampMs` = ?,`segmentType` = ?,`distanceKm` = ?,`fuelLitres` = ?,`avgRpm` = ?,`avgSpeedKmh` = ?,`startLat` = ?,`startLon` = ?,`endLat` = ?,`endLon` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TripSegmentEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getTripId());
        statement.bindLong(3, entity.getStartTimestampMs());
        if (entity.getEndTimestampMs() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getEndTimestampMs());
        }
        final String _tmp = __miraConverters.fromSegmentType(entity.getSegmentType());
        statement.bindString(5, _tmp);
        statement.bindDouble(6, entity.getDistanceKm());
        statement.bindDouble(7, entity.getFuelLitres());
        if (entity.getAvgRpm() == null) {
          statement.bindNull(8);
        } else {
          statement.bindDouble(8, entity.getAvgRpm());
        }
        if (entity.getAvgSpeedKmh() == null) {
          statement.bindNull(9);
        } else {
          statement.bindDouble(9, entity.getAvgSpeedKmh());
        }
        if (entity.getStartLat() == null) {
          statement.bindNull(10);
        } else {
          statement.bindDouble(10, entity.getStartLat());
        }
        if (entity.getStartLon() == null) {
          statement.bindNull(11);
        } else {
          statement.bindDouble(11, entity.getStartLon());
        }
        if (entity.getEndLat() == null) {
          statement.bindNull(12);
        } else {
          statement.bindDouble(12, entity.getEndLat());
        }
        if (entity.getEndLon() == null) {
          statement.bindNull(13);
        } else {
          statement.bindDouble(13, entity.getEndLon());
        }
        statement.bindLong(14, entity.getId());
      }
    };
  }

  @Override
  public Object insert(final TripSegmentEntity segment,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfTripSegmentEntity.insertAndReturnId(segment);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final TripSegmentEntity segment,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfTripSegmentEntity.handle(segment);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object getSegmentsForTrip(final long tripId,
      final Continuation<? super List<TripSegmentEntity>> $completion) {
    final String _sql = "SELECT * FROM trip_segments WHERE tripId = ? ORDER BY startTimestampMs ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tripId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<TripSegmentEntity>>() {
      @Override
      @NonNull
      public List<TripSegmentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTripId = CursorUtil.getColumnIndexOrThrow(_cursor, "tripId");
          final int _cursorIndexOfStartTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "startTimestampMs");
          final int _cursorIndexOfEndTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "endTimestampMs");
          final int _cursorIndexOfSegmentType = CursorUtil.getColumnIndexOrThrow(_cursor, "segmentType");
          final int _cursorIndexOfDistanceKm = CursorUtil.getColumnIndexOrThrow(_cursor, "distanceKm");
          final int _cursorIndexOfFuelLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelLitres");
          final int _cursorIndexOfAvgRpm = CursorUtil.getColumnIndexOrThrow(_cursor, "avgRpm");
          final int _cursorIndexOfAvgSpeedKmh = CursorUtil.getColumnIndexOrThrow(_cursor, "avgSpeedKmh");
          final int _cursorIndexOfStartLat = CursorUtil.getColumnIndexOrThrow(_cursor, "startLat");
          final int _cursorIndexOfStartLon = CursorUtil.getColumnIndexOrThrow(_cursor, "startLon");
          final int _cursorIndexOfEndLat = CursorUtil.getColumnIndexOrThrow(_cursor, "endLat");
          final int _cursorIndexOfEndLon = CursorUtil.getColumnIndexOrThrow(_cursor, "endLon");
          final List<TripSegmentEntity> _result = new ArrayList<TripSegmentEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TripSegmentEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpTripId;
            _tmpTripId = _cursor.getLong(_cursorIndexOfTripId);
            final long _tmpStartTimestampMs;
            _tmpStartTimestampMs = _cursor.getLong(_cursorIndexOfStartTimestampMs);
            final Long _tmpEndTimestampMs;
            if (_cursor.isNull(_cursorIndexOfEndTimestampMs)) {
              _tmpEndTimestampMs = null;
            } else {
              _tmpEndTimestampMs = _cursor.getLong(_cursorIndexOfEndTimestampMs);
            }
            final SegmentType _tmpSegmentType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfSegmentType);
            _tmpSegmentType = __miraConverters.toSegmentType(_tmp);
            final double _tmpDistanceKm;
            _tmpDistanceKm = _cursor.getDouble(_cursorIndexOfDistanceKm);
            final double _tmpFuelLitres;
            _tmpFuelLitres = _cursor.getDouble(_cursorIndexOfFuelLitres);
            final Double _tmpAvgRpm;
            if (_cursor.isNull(_cursorIndexOfAvgRpm)) {
              _tmpAvgRpm = null;
            } else {
              _tmpAvgRpm = _cursor.getDouble(_cursorIndexOfAvgRpm);
            }
            final Double _tmpAvgSpeedKmh;
            if (_cursor.isNull(_cursorIndexOfAvgSpeedKmh)) {
              _tmpAvgSpeedKmh = null;
            } else {
              _tmpAvgSpeedKmh = _cursor.getDouble(_cursorIndexOfAvgSpeedKmh);
            }
            final Double _tmpStartLat;
            if (_cursor.isNull(_cursorIndexOfStartLat)) {
              _tmpStartLat = null;
            } else {
              _tmpStartLat = _cursor.getDouble(_cursorIndexOfStartLat);
            }
            final Double _tmpStartLon;
            if (_cursor.isNull(_cursorIndexOfStartLon)) {
              _tmpStartLon = null;
            } else {
              _tmpStartLon = _cursor.getDouble(_cursorIndexOfStartLon);
            }
            final Double _tmpEndLat;
            if (_cursor.isNull(_cursorIndexOfEndLat)) {
              _tmpEndLat = null;
            } else {
              _tmpEndLat = _cursor.getDouble(_cursorIndexOfEndLat);
            }
            final Double _tmpEndLon;
            if (_cursor.isNull(_cursorIndexOfEndLon)) {
              _tmpEndLon = null;
            } else {
              _tmpEndLon = _cursor.getDouble(_cursorIndexOfEndLon);
            }
            _item = new TripSegmentEntity(_tmpId,_tmpTripId,_tmpStartTimestampMs,_tmpEndTimestampMs,_tmpSegmentType,_tmpDistanceKm,_tmpFuelLitres,_tmpAvgRpm,_tmpAvgSpeedKmh,_tmpStartLat,_tmpStartLon,_tmpEndLat,_tmpEndLon);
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
  public Flow<List<TripSegmentEntity>> observeSegmentsForTrip(final long tripId) {
    final String _sql = "SELECT * FROM trip_segments WHERE tripId = ? ORDER BY startTimestampMs ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tripId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"trip_segments"}, new Callable<List<TripSegmentEntity>>() {
      @Override
      @NonNull
      public List<TripSegmentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTripId = CursorUtil.getColumnIndexOrThrow(_cursor, "tripId");
          final int _cursorIndexOfStartTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "startTimestampMs");
          final int _cursorIndexOfEndTimestampMs = CursorUtil.getColumnIndexOrThrow(_cursor, "endTimestampMs");
          final int _cursorIndexOfSegmentType = CursorUtil.getColumnIndexOrThrow(_cursor, "segmentType");
          final int _cursorIndexOfDistanceKm = CursorUtil.getColumnIndexOrThrow(_cursor, "distanceKm");
          final int _cursorIndexOfFuelLitres = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelLitres");
          final int _cursorIndexOfAvgRpm = CursorUtil.getColumnIndexOrThrow(_cursor, "avgRpm");
          final int _cursorIndexOfAvgSpeedKmh = CursorUtil.getColumnIndexOrThrow(_cursor, "avgSpeedKmh");
          final int _cursorIndexOfStartLat = CursorUtil.getColumnIndexOrThrow(_cursor, "startLat");
          final int _cursorIndexOfStartLon = CursorUtil.getColumnIndexOrThrow(_cursor, "startLon");
          final int _cursorIndexOfEndLat = CursorUtil.getColumnIndexOrThrow(_cursor, "endLat");
          final int _cursorIndexOfEndLon = CursorUtil.getColumnIndexOrThrow(_cursor, "endLon");
          final List<TripSegmentEntity> _result = new ArrayList<TripSegmentEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TripSegmentEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpTripId;
            _tmpTripId = _cursor.getLong(_cursorIndexOfTripId);
            final long _tmpStartTimestampMs;
            _tmpStartTimestampMs = _cursor.getLong(_cursorIndexOfStartTimestampMs);
            final Long _tmpEndTimestampMs;
            if (_cursor.isNull(_cursorIndexOfEndTimestampMs)) {
              _tmpEndTimestampMs = null;
            } else {
              _tmpEndTimestampMs = _cursor.getLong(_cursorIndexOfEndTimestampMs);
            }
            final SegmentType _tmpSegmentType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfSegmentType);
            _tmpSegmentType = __miraConverters.toSegmentType(_tmp);
            final double _tmpDistanceKm;
            _tmpDistanceKm = _cursor.getDouble(_cursorIndexOfDistanceKm);
            final double _tmpFuelLitres;
            _tmpFuelLitres = _cursor.getDouble(_cursorIndexOfFuelLitres);
            final Double _tmpAvgRpm;
            if (_cursor.isNull(_cursorIndexOfAvgRpm)) {
              _tmpAvgRpm = null;
            } else {
              _tmpAvgRpm = _cursor.getDouble(_cursorIndexOfAvgRpm);
            }
            final Double _tmpAvgSpeedKmh;
            if (_cursor.isNull(_cursorIndexOfAvgSpeedKmh)) {
              _tmpAvgSpeedKmh = null;
            } else {
              _tmpAvgSpeedKmh = _cursor.getDouble(_cursorIndexOfAvgSpeedKmh);
            }
            final Double _tmpStartLat;
            if (_cursor.isNull(_cursorIndexOfStartLat)) {
              _tmpStartLat = null;
            } else {
              _tmpStartLat = _cursor.getDouble(_cursorIndexOfStartLat);
            }
            final Double _tmpStartLon;
            if (_cursor.isNull(_cursorIndexOfStartLon)) {
              _tmpStartLon = null;
            } else {
              _tmpStartLon = _cursor.getDouble(_cursorIndexOfStartLon);
            }
            final Double _tmpEndLat;
            if (_cursor.isNull(_cursorIndexOfEndLat)) {
              _tmpEndLat = null;
            } else {
              _tmpEndLat = _cursor.getDouble(_cursorIndexOfEndLat);
            }
            final Double _tmpEndLon;
            if (_cursor.isNull(_cursorIndexOfEndLon)) {
              _tmpEndLon = null;
            } else {
              _tmpEndLon = _cursor.getDouble(_cursorIndexOfEndLon);
            }
            _item = new TripSegmentEntity(_tmpId,_tmpTripId,_tmpStartTimestampMs,_tmpEndTimestampMs,_tmpSegmentType,_tmpDistanceKm,_tmpFuelLitres,_tmpAvgRpm,_tmpAvgSpeedKmh,_tmpStartLat,_tmpStartLon,_tmpEndLat,_tmpEndLon);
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
