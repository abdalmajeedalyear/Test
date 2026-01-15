package com.example.tesk;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;

public class DataBace extends SQLiteOpenHelper {
    // صحح الاسم من DataBace إلى DatabaseHelper

    private static final String DATABASE_NAME = "tasks.db";
    private static final int DATABASE_VERSION = 3;

    // اسم الجدول
    public static final String TABLE_TASKS = "tasks";

    // أسماء الأعمدة
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_COMPLETED = "completed";
    public static final String COLUMN_CREATED_AT = "created_at";
    public static final String COLUMN_DATE_Tesk = "COLUMN_DATE_Tesk";
    public static final String COLUMN_DATE = "COLUMN_DATE";
    public static final String COLUMN_description = "COLUMN_description";
    public static final String COLUMN_PRIORITY = "priority";

    public DataBace(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_TASKS_TABLE = "CREATE TABLE " + TABLE_TASKS + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_TITLE + " TEXT,"
                + COLUMN_DATE + " TEXT,"  // تغيير من DATE إلى TEXT
                + COLUMN_description + " TEXT,"
                + COLUMN_PRIORITY + " INTEGER DEFAULT 1,"
                + COLUMN_COMPLETED + " INTEGER DEFAULT 0,"
                + COLUMN_CREATED_AT + " TEXT DEFAULT CURRENT_TIMESTAMP"
                + ")";
        db.execSQL(CREATE_TASKS_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
        onCreate(db);
        if (oldVersion < 2) {
            // ⭐ إضافة عمود الأهمية إذا كان الترقية من إصدار قديم
            db.execSQL("ALTER TABLE " + TABLE_TASKS + " ADD COLUMN " + COLUMN_PRIORITY + " INTEGER DEFAULT 1");
        } else {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
            onCreate(db);
        }
    }

    // إضافة مهمة جديدة
    public long addTask(Tesk task) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, task.getTitle());
        values.put(COLUMN_description, task.getDescription());
        values.put(COLUMN_DATE, task.getDate());
        values.put(COLUMN_PRIORITY, task.getPriority());
        values.put(COLUMN_COMPLETED, task.isCompleted() ? 1 : 0);

        long result = db.insert(TABLE_TASKS, null, values);
        db.close();
        return result;
    }





    // ✅ دالة تحديث المهمة
    public boolean updateTask(Tesk task) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, task.getTitle());
        values.put(COLUMN_description, task.getDescription());
        values.put(COLUMN_DATE, task.getDate());
        values.put(COLUMN_PRIORITY, task.getPriority()); // ⭐ تحديث الأهمية
        values.put(COLUMN_COMPLETED, task.isCompleted() ? 1 : 0);

        // تحديث السجل
        int rowsAffected = db.update(
                TABLE_TASKS,
                values,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(task.getId())}
        );

        db.close();
        return rowsAffected > 0;
    }



    // جلب جميع المهام
    @SuppressLint("Range")
    public ArrayList<Tesk> getAllTasks() {
        ArrayList<Tesk> tasks = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(TABLE_TASKS,
                null, null, null, null, null, COLUMN_CREATED_AT + " DESC");

        if (cursor != null && cursor.moveToFirst()) {
            do {
                Tesk task = new Tesk();
                task.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                task.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)));
                task.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_description)));
                task.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                task.setPriority(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_PRIORITY)));
                task.setCompleted(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_COMPLETED)) == 1);
                tasks.add(task);
            } while (cursor.moveToNext());

            cursor.close();
        }

        db.close();
        return tasks;
    }
    // حذف مهمة
    public boolean deleteTask(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(TABLE_TASKS, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return result > 0;
    }

    // تحديث مهمة
    public boolean updateeTask(Tesk task) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, task.getTitle());
        values.put(COLUMN_COMPLETED, task.isCompleted() ? 1 : 0);

        int result = db.update(TABLE_TASKS, values, COLUMN_ID + " = ?",
                new String[]{String.valueOf(task.getId())});
        db.close();
        return result > 0;
    }



}