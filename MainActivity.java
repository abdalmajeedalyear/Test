package com.example.tesk;

import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private DataBace dataBace;
    private ArrayList<Tesk> contacts = new ArrayList<>();
    private ContactsAdapter adapter;
    private RecyclerView rv_tasks;
    private ViewGroup rootView;
    private FloatingActionButton fab_add_task;

    // إحصائيات
    private TextView tv_total_tasks, tv_completed_tasks, tv_active_tasks;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        dataBace = new DataBace(this);
        initializeViews();
        setupRecyclerView();
        setupFloatingButton();
        updateStatistics();
    }

    private void initializeViews() {
        rootView = findViewById(android.R.id.content);
        rv_tasks = findViewById(R.id.rv_tasks);
        fab_add_task = findViewById(R.id.fab_add_task);

        tv_total_tasks = findViewById(R.id.tv_total_tasks);
        tv_completed_tasks = findViewById(R.id.tv_completed_tasks);
        tv_active_tasks = findViewById(R.id.tv_active_tasks);
    }

    private void setupRecyclerView() {
        adapter = new ContactsAdapter(contacts, dataBace);
        rv_tasks.setAdapter(adapter);
        rv_tasks.setLayoutManager(new LinearLayoutManager(this));

        // جلب المهام من قاعدة البيانات
        loadTasksFromDatabase();
    }

    private void setupFloatingButton() {
        fab_add_task.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTaskBottomSheet();
            }
        });
    }

    private void showAddTaskBottomSheet() {
        final BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View bottomSheetView = LayoutInflater.from(this).inflate(R.layout.dialog_add_task, null);
        bottomSheetDialog.setContentView(bottomSheetView);
        bottomSheetDialog.setCancelable(true);

        // العناصر
        TextInputEditText etTitle = bottomSheetView.findViewById(R.id.et_task_title);
        TextInputEditText etDescription = bottomSheetView.findViewById(R.id.et_task_description);
        TextView tvSelectedDate = bottomSheetView.findViewById(R.id.tv_selected_date);
        View ivPickDate = bottomSheetView.findViewById(R.id.iv_pick_date);
        View btnCancel = bottomSheetView.findViewById(R.id.btn_cancel);
        View btnAdd = bottomSheetView.findViewById(R.id.btn_add);

        // ⭐ RadioGroup للأهمية
        RadioGroup rgPriority = bottomSheetView.findViewById(R.id.rg_priority);

        // ⭐ تحميل RadioButtons مباشرة للتأكد من وجودها
        RadioButton rbLow = bottomSheetView.findViewById(R.id.rb_low);
        RadioButton rbMedium = bottomSheetView.findViewById(R.id.rb_medium);
        RadioButton rbHigh = bottomSheetView.findViewById(R.id.rb_high);
        RadioButton rbUrgent = bottomSheetView.findViewById(R.id.rb_urgent);

        // ⭐ التحقق من أن الـ RadioButtons موجودة
        if (rbLow == null || rbMedium == null || rbHigh == null || rbUrgent == null) {
            Toast.makeText(this, "خطأ في تحميل خيارات الأهمية", Toast.LENGTH_SHORT).show();
            Log.e("RadioError", "RadioButtons not found in dialog_add_task.xml");
        }

        // ⭐ Listener للتتبع
        rgPriority.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                Log.d("RadioTest", "تم اختيار زر براديو ID: " + checkedId);

                // ⭐ تحويل الـ ID إلى نص للتحقق
                String selectedText = "غير محدد";
                View radioButton = bottomSheetView.findViewById(checkedId);
                if (radioButton instanceof RadioButton) {
                    selectedText = ((RadioButton) radioButton).getText().toString();
                }

//                Toast.makeText(MainActivity.this,
//                        "تم تغيير الاختيار إلى: " + selectedText,
//                        Toast.LENGTH_SHORT).show();
            }
        });

        // تعيين التاريخ الحالي
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(Calendar.getInstance().getTime());
        tvSelectedDate.setText("اليوم");

        // منتقي التاريخ
        ivPickDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar calendar = Calendar.getInstance();
                DatePickerDialog datePickerDialog = new DatePickerDialog(
                        MainActivity.this,
                        new DatePickerDialog.OnDateSetListener() {
                            @Override
                            public void onDateSet(DatePicker view, int year, int month, int day) {
                                String selectedDate = String.format(Locale.getDefault(),
                                        "%d-%02d-%02d", year, month + 1, day);
                                tvSelectedDate.setText(selectedDate);
                            }
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                );
                datePickerDialog.show();
            }
        });

        // زر الإلغاء
        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                bottomSheetDialog.dismiss();
            }
        });

        // زر الإضافة
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String title = etTitle.getText().toString().trim();
                String description = etDescription.getText().toString().trim();
                String date = tvSelectedDate.getText().toString();

                if (title.isEmpty()) {
                    etTitle.setError("الرجاء إدخال عنوان المهمة");
                    return;
                }

                // ⭐ الطريقة الآمنة: التحقق من كل RadioButton مباشرة
                int priority = Tesk.PRIORITY_MEDIUM; // افتراضي

                if (rbLow.isChecked()) {
                    priority = Tesk.PRIORITY_LOW;
                } else if (rbMedium.isChecked()) {
                    priority = Tesk.PRIORITY_MEDIUM;
                } else if (rbHigh.isChecked()) {
                    priority = Tesk.PRIORITY_HIGH;
                } else if (rbUrgent.isChecked()) {
                    priority = Tesk.PRIORITY_URGENT;
                }

                // ⭐ إذا لم يختار أي شيء (كلها false)
                if (!rbLow.isChecked() && !rbMedium.isChecked() &&
                        !rbHigh.isChecked() && !rbUrgent.isChecked()) {
                    // يمكنك طلب منه الاختيار أو استخدام الافتراضي
                    // Toast.makeText(MainActivity.this, "الرجاء اختيار مستوى الأهمية", Toast.LENGTH_SHORT).show();
                    // return;
                    priority = Tesk.PRIORITY_MEDIUM; // استخدم الافتراضي
                }

                // إذا كان التاريخ "اليوم"، استبدله بالتاريخ الفعلي
                if (date.equals("اليوم")) {
                    date = currentDate;
                }

                Tesk newTask = new Tesk(title, description);
                newTask.setDate(date);
                newTask.setPriority(priority); // ⭐ هذا السطر مهم!

                long newId = dataBace.addTask(newTask);

                if (newId != -1) {
                    newTask.setId((int) newId);
                    contacts.add(0, newTask);
                    adapter.notifyItemInserted(0);
                    rv_tasks.smoothScrollToPosition(0);

                    updateStatistics();
                    bottomSheetDialog.dismiss();

                    Toast.makeText(MainActivity.this,
                            "تمت إضافة المهمة ✓\n" +
                                    "العنوان: " + title + "\n" +
                                    "الأهمية: " + newTask.getPriorityName(),
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(MainActivity.this, "❌ خطأ في إضافة المهمة", Toast.LENGTH_SHORT).show();
                }
            }
        });

        bottomSheetDialog.show();
    }

    private void loadTasksFromDatabase() {
        contacts.clear();
        ArrayList<Tesk> dbTasks = dataBace.getAllTasks();

        if (dbTasks != null) {
            contacts.addAll(dbTasks);
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        updateStatistics();
    }

    public  void updateStatistics() {
        int total = contacts.size();
        int completed = 0;

        for (Tesk task : contacts) {
            if (task.isCompleted()) {
                completed++;
            }
        }

        tv_total_tasks.setText(String.valueOf(total));
        tv_completed_tasks.setText(String.valueOf(completed));
        tv_active_tasks.setText(String.valueOf(total - completed));
    }

    public void updateSelectionMode(boolean isSelectionMode, int selectedCount) {
        if (isSelectionMode) {
            // أظهر شريط الإجراءات عند التحديد
            Toast.makeText(this, "تم تحديد " + selectedCount + " مهمة", Toast.LENGTH_SHORT).show();

            // يمكنك إضافة شريط أدوات هنا
            // showSelectionToolbar(selectedCount);
        } else {
            // اخفاء شريط الإجراءات
            // hideSelectionToolbar();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            loadTasksFromDatabase();
        }
    }




    // ⭐ أضف هذه الدالة
    public View getRootViewForSnackbar() {
        return findViewById(android.R.id.content);
    }

    // ⭐ أضف هذه الدالة
    public RecyclerView getRecyclerView() {
        return rv_tasks;
    }

}