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
import com.mirafuel.ledger.database.entity.VehicleEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class VehicleDao_Impl implements VehicleDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<VehicleEntity> __insertionAdapterOfVehicleEntity;

  private final EntityDeletionOrUpdateAdapter<VehicleEntity> __updateAdapterOfVehicleEntity;

  public VehicleDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfVehicleEntity = new EntityInsertionAdapter<VehicleEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `vehicles` (`id`,`manufacturer`,`model`,`modelYear`,`chassisCode`,`displacementCc`,`fuelType`,`calibrationId`,`cvn`,`expectedProtocol`,`preferredEcuAddress`,`isActive`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final VehicleEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getManufacturer());
        statement.bindString(3, entity.getModel());
        statement.bindLong(4, entity.getModelYear());
        statement.bindString(5, entity.getChassisCode());
        statement.bindLong(6, entity.getDisplacementCc());
        statement.bindString(7, entity.getFuelType());
        statement.bindString(8, entity.getCalibrationId());
        statement.bindString(9, entity.getCvn());
        statement.bindString(10, entity.getExpectedProtocol());
        statement.bindString(11, entity.getPreferredEcuAddress());
        final int _tmp = entity.isActive() ? 1 : 0;
        statement.bindLong(12, _tmp);
      }
    };
    this.__updateAdapterOfVehicleEntity = new EntityDeletionOrUpdateAdapter<VehicleEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `vehicles` SET `id` = ?,`manufacturer` = ?,`model` = ?,`modelYear` = ?,`chassisCode` = ?,`displacementCc` = ?,`fuelType` = ?,`calibrationId` = ?,`cvn` = ?,`expectedProtocol` = ?,`preferredEcuAddress` = ?,`isActive` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final VehicleEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getManufacturer());
        statement.bindString(3, entity.getModel());
        statement.bindLong(4, entity.getModelYear());
        statement.bindString(5, entity.getChassisCode());
        statement.bindLong(6, entity.getDisplacementCc());
        statement.bindString(7, entity.getFuelType());
        statement.bindString(8, entity.getCalibrationId());
        statement.bindString(9, entity.getCvn());
        statement.bindString(10, entity.getExpectedProtocol());
        statement.bindString(11, entity.getPreferredEcuAddress());
        final int _tmp = entity.isActive() ? 1 : 0;
        statement.bindLong(12, _tmp);
        statement.bindLong(13, entity.getId());
      }
    };
  }

  @Override
  public Object insert(final VehicleEntity vehicle, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfVehicleEntity.insertAndReturnId(vehicle);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final VehicleEntity vehicle, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfVehicleEntity.handle(vehicle);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<VehicleEntity> observeActiveVehicle() {
    final String _sql = "SELECT * FROM vehicles WHERE isActive = 1 LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"vehicles"}, new Callable<VehicleEntity>() {
      @Override
      @Nullable
      public VehicleEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfManufacturer = CursorUtil.getColumnIndexOrThrow(_cursor, "manufacturer");
          final int _cursorIndexOfModel = CursorUtil.getColumnIndexOrThrow(_cursor, "model");
          final int _cursorIndexOfModelYear = CursorUtil.getColumnIndexOrThrow(_cursor, "modelYear");
          final int _cursorIndexOfChassisCode = CursorUtil.getColumnIndexOrThrow(_cursor, "chassisCode");
          final int _cursorIndexOfDisplacementCc = CursorUtil.getColumnIndexOrThrow(_cursor, "displacementCc");
          final int _cursorIndexOfFuelType = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelType");
          final int _cursorIndexOfCalibrationId = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationId");
          final int _cursorIndexOfCvn = CursorUtil.getColumnIndexOrThrow(_cursor, "cvn");
          final int _cursorIndexOfExpectedProtocol = CursorUtil.getColumnIndexOrThrow(_cursor, "expectedProtocol");
          final int _cursorIndexOfPreferredEcuAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "preferredEcuAddress");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final VehicleEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpManufacturer;
            _tmpManufacturer = _cursor.getString(_cursorIndexOfManufacturer);
            final String _tmpModel;
            _tmpModel = _cursor.getString(_cursorIndexOfModel);
            final int _tmpModelYear;
            _tmpModelYear = _cursor.getInt(_cursorIndexOfModelYear);
            final String _tmpChassisCode;
            _tmpChassisCode = _cursor.getString(_cursorIndexOfChassisCode);
            final int _tmpDisplacementCc;
            _tmpDisplacementCc = _cursor.getInt(_cursorIndexOfDisplacementCc);
            final String _tmpFuelType;
            _tmpFuelType = _cursor.getString(_cursorIndexOfFuelType);
            final String _tmpCalibrationId;
            _tmpCalibrationId = _cursor.getString(_cursorIndexOfCalibrationId);
            final String _tmpCvn;
            _tmpCvn = _cursor.getString(_cursorIndexOfCvn);
            final String _tmpExpectedProtocol;
            _tmpExpectedProtocol = _cursor.getString(_cursorIndexOfExpectedProtocol);
            final String _tmpPreferredEcuAddress;
            _tmpPreferredEcuAddress = _cursor.getString(_cursorIndexOfPreferredEcuAddress);
            final boolean _tmpIsActive;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsActive);
            _tmpIsActive = _tmp != 0;
            _result = new VehicleEntity(_tmpId,_tmpManufacturer,_tmpModel,_tmpModelYear,_tmpChassisCode,_tmpDisplacementCc,_tmpFuelType,_tmpCalibrationId,_tmpCvn,_tmpExpectedProtocol,_tmpPreferredEcuAddress,_tmpIsActive);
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
  public Object getActiveVehicle(final Continuation<? super VehicleEntity> $completion) {
    final String _sql = "SELECT * FROM vehicles WHERE isActive = 1 LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<VehicleEntity>() {
      @Override
      @Nullable
      public VehicleEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfManufacturer = CursorUtil.getColumnIndexOrThrow(_cursor, "manufacturer");
          final int _cursorIndexOfModel = CursorUtil.getColumnIndexOrThrow(_cursor, "model");
          final int _cursorIndexOfModelYear = CursorUtil.getColumnIndexOrThrow(_cursor, "modelYear");
          final int _cursorIndexOfChassisCode = CursorUtil.getColumnIndexOrThrow(_cursor, "chassisCode");
          final int _cursorIndexOfDisplacementCc = CursorUtil.getColumnIndexOrThrow(_cursor, "displacementCc");
          final int _cursorIndexOfFuelType = CursorUtil.getColumnIndexOrThrow(_cursor, "fuelType");
          final int _cursorIndexOfCalibrationId = CursorUtil.getColumnIndexOrThrow(_cursor, "calibrationId");
          final int _cursorIndexOfCvn = CursorUtil.getColumnIndexOrThrow(_cursor, "cvn");
          final int _cursorIndexOfExpectedProtocol = CursorUtil.getColumnIndexOrThrow(_cursor, "expectedProtocol");
          final int _cursorIndexOfPreferredEcuAddress = CursorUtil.getColumnIndexOrThrow(_cursor, "preferredEcuAddress");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final VehicleEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpManufacturer;
            _tmpManufacturer = _cursor.getString(_cursorIndexOfManufacturer);
            final String _tmpModel;
            _tmpModel = _cursor.getString(_cursorIndexOfModel);
            final int _tmpModelYear;
            _tmpModelYear = _cursor.getInt(_cursorIndexOfModelYear);
            final String _tmpChassisCode;
            _tmpChassisCode = _cursor.getString(_cursorIndexOfChassisCode);
            final int _tmpDisplacementCc;
            _tmpDisplacementCc = _cursor.getInt(_cursorIndexOfDisplacementCc);
            final String _tmpFuelType;
            _tmpFuelType = _cursor.getString(_cursorIndexOfFuelType);
            final String _tmpCalibrationId;
            _tmpCalibrationId = _cursor.getString(_cursorIndexOfCalibrationId);
            final String _tmpCvn;
            _tmpCvn = _cursor.getString(_cursorIndexOfCvn);
            final String _tmpExpectedProtocol;
            _tmpExpectedProtocol = _cursor.getString(_cursorIndexOfExpectedProtocol);
            final String _tmpPreferredEcuAddress;
            _tmpPreferredEcuAddress = _cursor.getString(_cursorIndexOfPreferredEcuAddress);
            final boolean _tmpIsActive;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsActive);
            _tmpIsActive = _tmp != 0;
            _result = new VehicleEntity(_tmpId,_tmpManufacturer,_tmpModel,_tmpModelYear,_tmpChassisCode,_tmpDisplacementCc,_tmpFuelType,_tmpCalibrationId,_tmpCvn,_tmpExpectedProtocol,_tmpPreferredEcuAddress,_tmpIsActive);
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
