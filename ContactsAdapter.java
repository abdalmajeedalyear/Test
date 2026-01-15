package com.example.tesk;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ContactsAdapter extends RecyclerView.Adapter<ContactsAdapter.ViewHolder> {

    private List<Tesk> contactsList;
    private DataBace dataBace;
    private Context context;
    private boolean isSelectionMode = false;
    private List<Integer> selectedItems = new ArrayList<>();
    // ⭐⭐ أضف هذه الثوابت على مستوى الكلاس
    private static final int SWIPE_THRESHOLD = 100;
    private static final int MAX_SWIPE = 200;

    // ⭐ متغيرات للسحب والحذف
    private Tesk pendingDeleteTask = null;
    private int pendingDeletePosition = -1;
    private android.widget.Toast deleteToast = null;

    public ContactsAdapter(List<Tesk> contacts, DataBace db) {
        this.contactsList = contacts;
        this.dataBace = db;
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        CardView cardTask;
        TextView tv_title, tv_description, tv_task_date;
        ImageView iv_check, iv_more, iv_drag_handle;
        LinearLayout layout_hidden_actions;
        View view_color_indicator;
        MaterialCardView delete_card, edit_card; // أضف هذه

        // ⭐ العناصر الجديدة للحالة
        MaterialCardView cardCompletion;
        ImageView ivCompleted, ivIncomplete, ivCompletionEffect;
        View view_completed_indicator; // مؤشر إضافي

        ImageView iv_swipe_hint;
        ProgressBar progress_swipe;


        // ⭐ اجعل هذه العناصر @Nullable
        @Nullable
        ImageView iv_delete_hint;





        public ViewHolder(View itemView) {
            super(itemView);
            cardTask = itemView.findViewById(R.id.card_task);
            tv_title = itemView.findViewById(R.id.tv_title);
            tv_description = itemView.findViewById(R.id.tv_description);
            tv_task_date = itemView.findViewById(R.id.tv_task_date);
            iv_check = itemView.findViewById(R.id.iv_check);
            iv_more = itemView.findViewById(R.id.iv_more);
            iv_drag_handle = itemView.findViewById(R.id.iv_drag_handle);
            layout_hidden_actions = itemView.findViewById(R.id.layout_hidden_actions);
            view_color_indicator = itemView.findViewById(R.id.view_color_indicator);

            // تهيئة الأزرار المخفية
            delete_card = itemView.findViewById(R.id.delete_card);
            edit_card = itemView.findViewById(R.id.edit_card);

            // ⭐ تهيئة عناصر الحالة
            cardCompletion = itemView.findViewById(R.id.card_completion);
            ivCompleted = itemView.findViewById(R.id.iv_completed);
            ivIncomplete = itemView.findViewById(R.id.iv_incomplete);
            ivCompletionEffect = itemView.findViewById(R.id.iv_completion_effect);
            view_completed_indicator = itemView.findViewById(R.id.view_completed_indicator);

            iv_swipe_hint = itemView.findViewById(R.id.iv_swipe_hint);
            progress_swipe = itemView.findViewById(R.id.progress_swipe);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_layout, parent, false);
        return new ViewHolder(itemView);
    }

    @Override

    public void onBindViewHolder(ViewHolder holder, @SuppressLint("RecyclerView") int position) {
        Tesk contact = contactsList.get(position);
        context = holder.itemView.getContext();

        // عرض البيانات
        holder.tv_title.setText(contact.getTitle() != null ? contact.getTitle() : "بدون عنوان");
        holder.tv_description.setText(contact.getDescription() != null ? contact.getDescription() : "بدون وصف");
        holder.tv_task_date.setText(contact.getDate() != null ? contact.getDate() : "بدون تاريخ");


        // ⭐⭐ الجديد: تلوين المؤشر حسب الأهمية
        int priorityColor = getPriorityColor(contact.getPriority());
        holder.view_color_indicator.setBackgroundColor(ContextCompat.getColor(context, priorityColor));

        // ⭐ اختيارياً: عرض نص الأهمية
        // holder.tv_priority.setText(contact.getPriorityName());


        // تحديث حالة التحديد
        updateSelectionUI(holder, position);

        // 1️⃣ الضغط الطويل للاختيار
        holder.cardTask.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                toggleSelection(position);
                return true;
            }
        });

        // ⭐⭐⭐ تحديث واجهة حالة المهمة
        updateCompletionUI(holder, contact);

        // ⭐⭐⭐ إضافة Listener لزر الحالة
        holder.cardCompletion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleTaskCompletion(position, contact, holder);
            }
        });

        // 2️⃣ الضغط العادي للتفاصيل
        holder.cardTask.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isSelectionMode) {
                    toggleSelection(position);
                } else {
                    // عرض تفاصيل المهمة
                    showTaskDetails(position, contact);
                }
            }
        });

        // 3️⃣ زر المزيد للخيارات
        holder.iv_more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMoreOptions(v, position, contact);
            }
        });

        // 4️⃣ إعدادات الأزرار المخفية
        if (holder.delete_card != null) {
            holder.delete_card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    deleteTask(position);
                }
            });
        }

        if (holder.edit_card != null) {
            holder.edit_card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showEditTaskDialog(v, position, contact);
                }
            });
        }


        if (holder.delete_card != null) {
            holder.delete_card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // ⭐ أولاً: إعادة البطاقة لمكانها
                    resetCardPosition(holder);
                    // ⭐ ثانياً: تنفيذ الحذف
                    deleteTask(position);
                }
            });
        }

        if (holder.edit_card != null) {
            holder.edit_card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // ⭐ أولاً: إعادة البطاقة لمكانها
                    resetCardPosition(holder);
                    // ⭐ ثانياً: فتح نافذة التعديل
                    showEditTaskDialog(v, position, contact);
                }
            });
        }

        // 5️⃣ السحب لإظهار الأزرار (مبسط)
        setupSwipeActions(holder, position);
    }


    // ⭐ دالة مساعدة للحصول على لون الأهمية
    private int getPriorityColor(int priority) {
        switch (priority) {
            case Tesk.PRIORITY_LOW:
                return R.color.priority_low;
            case Tesk.PRIORITY_MEDIUM:
                return R.color.priority_medium;
            case Tesk.PRIORITY_HIGH:
                return R.color.priority_high;
            case Tesk.PRIORITY_URGENT:
                return R.color.priority_urgent;
            default:
                return R.color.priority_medium;
        }
    }

    // ✅ وظيفة الضغط الطويل للتحديد
    private void toggleSelection(int position) {
        if (selectedItems.contains(position)) {
            selectedItems.remove(Integer.valueOf(position));
        } else {
            selectedItems.add(position);
        }

        isSelectionMode = !selectedItems.isEmpty();
        notifyItemChanged(position);

        // تحديث شريط الإجراءات في Activity
        if (context instanceof MainActivity) {
            ((MainActivity) context).updateSelectionMode(isSelectionMode, selectedItems.size());
        }
    }

    // ✅ تحديث واجهة التحديد
    private void updateSelectionUI(ViewHolder holder, int position) {
        if (isSelectionMode && selectedItems.contains(position)) {
            holder.iv_check.setVisibility(View.VISIBLE);
            // لون خلفية التحديد
            holder.cardTask.setCardBackgroundColor(ContextCompat.getColor(context, R.color.primary_light));
        } else {
            holder.iv_check.setVisibility(View.INVISIBLE);
            holder.cardTask.setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_background));
        }

        // إظهار/إخفاء زر المزيد
        holder.iv_more.setVisibility(isSelectionMode ? View.GONE : View.VISIBLE);
    }

    // ✅ إعدادات السحب (مبسطة)

    // في طريقة setupSwipeActions في ContactsAdapter.java



    // ✅ التعامل مع السحب
    private void handleSwipe(ViewHolder holder, float diffX) {
        if (diffX < -100) { // سحب لليسار
            holder.cardTask.setTranslationX(Math.max(diffX, -200));
            holder.layout_hidden_actions.setVisibility(View.VISIBLE);
            holder.layout_hidden_actions.setAlpha(Math.min(Math.abs(diffX) / 200, 1f));
        } else if (diffX > 100) { // سحب لليمين
            holder.cardTask.setTranslationX(Math.min(diffX, 0));
        }
    }

    // ✅ التعامل مع نهاية السحب
    private void handleSwipeEnd(ViewHolder holder, float diffX) {
        if (diffX < -SWIPE_THRESHOLD) {
            // إذا تجاوز عتبة السحب، إظهار الأزرار بالكامل
            holder.cardTask.animate()
                    .translationX(-MAX_SWIPE)
                    .setDuration(200)
                    .start();

            holder.layout_hidden_actions.animate()
                    .alpha(1f)
                    .setDuration(200)
                    .start();
        } else {
            // إذا لم يتجاوز العتبة، إعادة البطاقة
            resetCardPosition(holder);
        }
    }

    // دالة لإعادة البطاقة لمكانها
    // ✅ دالة لإعادة البطاقة لمكانها
    private void resetCardPosition(ViewHolder holder) {
        holder.cardTask.animate()
                .translationX(0)
                .setDuration(200)
                .start();

        holder.layout_hidden_actions.animate()
                .alpha(0f)
                .setDuration(200)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        holder.layout_hidden_actions.setVisibility(View.GONE);
                    }
                })
                .start();
    }


    // ✅ عرض تفاصيل المهمة (مبسطة)
    private void showTaskDetails(int position, Tesk task) {
        String details = "العنوان: " + task.getTitle() + "\n" +
                "الوصف: " + task.getDescription() + "\n" +
                "التاريخ: " + task.getDate();

        new AlertDialog.Builder(context)
                .setTitle("تفاصيل المهمة")
                .setMessage(details)
                .setPositiveButton("موافق", null)
                .show();
    }

    // ✅ عرض خيارات أكثر
    private void showMoreOptions(View v, int position, Tesk task) {
        PopupMenu popupMenu = new PopupMenu(context, v);
        popupMenu.inflate(R.menu.task_options_menu);

        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                int itemId = item.getItemId();

                if (itemId == R.id.menu_edit) {
                    showEditTaskDialog(v, position, task);
                    return true;
                } else if (itemId == R.id.menu_delete) {
                    deleteTask(position);
                    return true;
                } else if (itemId == R.id.menu_share) {
                    shareTask(task);
                    return true;
                } else if (itemId == R.id.menu_toggle_complete) {
                    toggleTaskCompletionQuick(position, task);
                    return true;
                } else if (itemId == R.id.menu_duplicate) {
                    duplicateTask(task);
                    return true;
                }
                return false;
            }
        });

        popupMenu.show();
    }

    // ✅ عرض نافذة التعديل
    private void showEditTaskDialog(View view, final int position, Tesk task) {
        final BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_task, null);
        bottomSheetDialog.setContentView(dialogView);

        final TextInputEditText etTitle = dialogView.findViewById(R.id.et_edit_title);
        final TextInputEditText etDescription = dialogView.findViewById(R.id.et_edit_description);

        final TextView tvSelectedDate = dialogView.findViewById(R.id.tv_selected_edit_date);
        //etDate
        final ImageView ivPickDate = dialogView.findViewById(R.id.iv_edit_pick_date);

        Button btnCancel = dialogView.findViewById(R.id.btn_cancel);
        Button btnSave = dialogView.findViewById(R.id.btn_save);
        // ⭐ الجديد: RadioGroup للأهمية
        RadioGroup rgPriority = dialogView.findViewById(R.id.rg_priority);

        // تعبئة البيانات الحالية
        etTitle.setText(task.getTitle());
        etDescription.setText(task.getDescription());
        tvSelectedDate.setText(task.getDate() != null && !task.getDate().isEmpty() ? task.getDate() : "اليوم");

        // ⭐ تعيين الأهمية الحالية
        switch (task.getPriority()) {
            case Tesk.PRIORITY_LOW:
                rgPriority.check(R.id.rb_low);
                break;
            case Tesk.PRIORITY_MEDIUM:
                rgPriority.check(R.id.rb_medium);
                break;
            case Tesk.PRIORITY_HIGH:
                rgPriority.check(R.id.rb_high);
                break;
            case Tesk.PRIORITY_URGENT:
                rgPriority.check(R.id.rb_urgent);
                break;
            default:
                rgPriority.check(R.id.rb_medium);
        }

        // ⭐ منتقي التاريخ - تحديث
        View.OnClickListener datePickerClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePickerDialogForTextView(v, tvSelectedDate);
            }
        };

        tvSelectedDate.setOnClickListener(datePickerClickListener);
        ivPickDate.setOnClickListener(datePickerClickListener);


        // زر الإلغاء
        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                bottomSheetDialog.dismiss();
            }
        });

        // زر الحفظ
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String newTitle = etTitle.getText().toString().trim();
                String newDescription = etDescription.getText().toString().trim();
                String newDate = tvSelectedDate.getText().toString();

                if (newTitle.isEmpty()) {
                    Toast.makeText(context, "الرجاء إدخال العنوان", Toast.LENGTH_SHORT).show();
                    return;
                }

                // ⭐ تحديد مستوى الأهمية الجديد
                int newPriority = Tesk.PRIORITY_MEDIUM;
                int selectedRadioId = rgPriority.getCheckedRadioButtonId();
                if (selectedRadioId == R.id.rb_low) {
                    newPriority = Tesk.PRIORITY_LOW;
                } else if (selectedRadioId == R.id.rb_medium) {
                    newPriority = Tesk.PRIORITY_MEDIUM;
                } else if (selectedRadioId == R.id.rb_high) {
                    newPriority = Tesk.PRIORITY_HIGH;
                } else if (selectedRadioId == R.id.rb_urgent) {
                    newPriority = Tesk.PRIORITY_URGENT;
                }

                // تحديث الكائن
                task.setTitle(newTitle);
                task.setDescription(newDescription);
                if (newDate.equals("اليوم")) {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    newDate = sdf.format(new Date());
                }

                task.setDate(newDate);
                task.setPriority(newPriority); // ⭐ تحديث الأهمية

                // تحديث في قاعدة البيانات
                boolean updated = dataBace.updateTask(task);

                if (updated) {
                    // تحديث الـ RecyclerView
                    notifyItemChanged(position);
                    Toast.makeText(context, "تم التحديث بنجاح", Toast.LENGTH_SHORT).show();
                    bottomSheetDialog.dismiss();
                } else {
                    Toast.makeText(context, "فشل التحديث", Toast.LENGTH_SHORT).show();
                }
            }
        });

        bottomSheetDialog.show();
    }

    // ⭐ دالة جديدة لمنتقي التاريخ لـ TextView
    private void showDatePickerDialogForTextView(View view, final TextView tvDate) {
        final Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                context,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        String selectedDate = String.format(Locale.getDefault(),
                                "%d-%02d-%02d", year, month + 1, dayOfMonth);
                        tvDate.setText(selectedDate);
                    }
                },
                year, month, day
        );

        datePickerDialog.show();
    }




    // ✅ منتقي التاريخ
    private void showDatePickerDialog(View view, final EditText etDate) {
        final Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                context,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        String selectedDate = year + "-" + (month + 1) + "-" + dayOfMonth;
                        etDate.setText(selectedDate);
                    }
                },
                year, month, day
        );

        datePickerDialog.show();
    }

    // ✅ حذف المهمة
    private void deleteTask(int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("حذف المهمة")
                .setMessage("هل أنت متأكد من حذف هذه المهمة؟")
                .setPositiveButton("نعم", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Tesk taskToDelete = contactsList.get(position);
                        boolean deletedFromDB = dataBace.deleteTask(taskToDelete.getId());

                        if (deletedFromDB) {
                            contactsList.remove(position);
                            notifyItemRemoved(position);
                            notifyItemRangeChanged(position, contactsList.size());
                            Toast.makeText(context, "تم الحذف", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("لا", null)
                .show();
    }

    // ✅ مشاركة المهمة
    private void shareTask(Tesk task) {
        String shareText = "المهمة: " + task.getTitle() + "\n" +
                "الوصف: " + task.getDescription() + "\n" +
                "التاريخ: " + task.getDate();

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة المهمة"));
    }

    // ✅ نسخ المهمة
    private void duplicateTask(Tesk task) {
        Tesk newTask = new Tesk(task.getTitle() + " (نسخة)", task.getDescription());
        newTask.setDate(task.getDate());

        long newId = dataBace.addTask(newTask);
        if (newId != -1) {
            newTask.setId((int) newId);
            contactsList.add(0, newTask);
            notifyItemInserted(0);
            Toast.makeText(context, "تم نسخ المهمة", Toast.LENGTH_SHORT).show();
        }
    }



    // ⭐ دالة لتحديث واجهة الحالة
    private void updateCompletionUI(ViewHolder holder, Tesk task) {
        if (task.isCompleted()) {
            // حالة: مكتمل
            holder.ivCompleted.setVisibility(View.VISIBLE);
            holder.ivIncomplete.setVisibility(View.GONE);

            // تأثيرات إضافية
            holder.cardCompletion.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.completed_light));
            holder.tv_title.setPaintFlags(holder.tv_title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tv_title.setTextColor(ContextCompat.getColor(context, R.color.text_tertiary));

            // إذا كان هناك مؤشر إضافي
            if (holder.view_completed_indicator != null) {
                holder.view_completed_indicator.setBackgroundColor(
                        ContextCompat.getColor(context, R.color.completed_color));
            }

        } else {
            // حالة: غير مكتمل
            holder.ivCompleted.setVisibility(View.GONE);
            holder.ivIncomplete.setVisibility(View.VISIBLE);

            // إعادة التأثيرات
            holder.cardCompletion.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.card_background));
            holder.tv_title.setPaintFlags(holder.tv_title.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.tv_title.setTextColor(ContextCompat.getColor(context, R.color.text_primary));

            // إذا كان هناك مؤشر إضافي
            if (holder.view_completed_indicator != null) {
                holder.view_completed_indicator.setBackgroundColor(
                        ContextCompat.getColor(context, getPriorityColor(task.getPriority())));
            }
        }
    }

    // ⭐ دالة لتغيير حالة المهمة مع تأثيرات
    private void toggleTaskCompletion(int position, Tesk task, ViewHolder holder) {
        boolean newState = !task.isCompleted();
        task.setCompleted(newState);

        // ⭐ تأثير النقر
        showCompletionEffect(holder);

        // ⭐ تحديث قاعدة البيانات
        boolean updated = dataBace.updateTask(task);

        if (updated) {
            // ⭐ تحديث الواجهة مع تأثير متحرك
            updateCompletionUI(holder, task);

            // ⭐ تحديث الإحصائيات في MainActivity
            if (context instanceof MainActivity) {
                ((MainActivity) context).updateStatistics();
            }

            // ⭐ رسالة تأكيد
            String message = newState ? "✓ تم إكمال المهمة" : "↺ تم إعادة فتح المهمة";
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show();

        } else {
            Toast.makeText(context, "❌ حدث خطأ في تحديث الحالة", Toast.LENGTH_SHORT).show();
        }
    }

    // ⭐ تأثير مرئي عند النقر
    private void showCompletionEffect(ViewHolder holder) {
        // تأثير التكبير
        holder.cardCompletion.animate()
                .scaleX(0.8f)
                .scaleY(0.8f)
                .setDuration(100)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        holder.cardCompletion.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(100)
                                .start();
                    }
                }).start();

        // تأثير التلاشي (اختياري)
        holder.ivCompletionEffect.setVisibility(View.VISIBLE);
        holder.ivCompletionEffect.animate()
                .alpha(1f)
                .setDuration(200)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        holder.ivCompletionEffect.animate()
                                .alpha(0f)
                                .setDuration(300)
                                .withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        holder.ivCompletionEffect.setVisibility(View.INVISIBLE);
                                    }
                                }).start();
                    }
                }).start();
    }

    // دالة سريعة لتغيير الحالة
    private void toggleTaskCompletionQuick(int position, Tesk task) {
        task.setCompleted(!task.isCompleted());
        dataBace.updateTask(task);
        notifyItemChanged(position);

        if (context instanceof MainActivity) {
            ((MainActivity) context).updateStatistics();
        }
    }



    // ⭐ دالة السحب الجديدة
    private void setupSwipeActions(ViewHolder holder, int position) {
        holder.cardTask.setOnTouchListener(new View.OnTouchListener() {
            private float startX = 0;
            private float lastX = 0;
            private boolean isSwiping = false;
            private boolean isSwipeConfirmed = false;
            private final int SWIPE_THRESHOLD = 80; // عتبة منخفضة لبدء السحب
            private final int DELETE_THRESHOLD = 180; // عتبة الحذف
            private final int MAX_SWIPE = 400; // أقصى مسافة سحب
            private final float RETURN_THRESHOLD = 0.3f; // 30% للعودة

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = event.getRawX();
                        lastX = startX;
                        isSwiping = false;
                        isSwipeConfirmed = false;

                        // إخفاء الأزرار المخفية إذا كانت ظاهرة
                        if (holder.layout_hidden_actions.getVisibility() == View.VISIBLE) {
                            //resetHiddenActions(holder);
                        }
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float currentX = event.getRawX();
                        float diffX = currentX - startX;
                        float deltaX = currentX - lastX;
                        lastX = currentX;

                        // إذا لم نبدأ السحب بعد، تحقق من بدايته
                        if (!isSwipeConfirmed) {
                            if (Math.abs(diffX) > SWIPE_THRESHOLD && diffX < 0) {
                                isSwipeConfirmed = true;
                                isSwiping = true;
                                // منع التمرير الرأسي
                                v.getParent().requestDisallowInterceptTouchEvent(true);
                            }
                        }

                        if (isSwipeConfirmed && diffX < 0) {
                            isSwiping = true;

                            // حساب المسافة مع تأثير مرن
                            float swipeDistance = calculateSwipeDistance(diffX);

                            // تحريك البطاقة
                            holder.cardTask.setTranslationX(swipeDistance);

                            // تحديث الشفافية والتأثيرات
                            updateSwipeEffects(holder, swipeDistance);

                            return true;
                        }
                        return false;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (isSwiping) {
                            float finalDiffX = event.getRawX() - startX;

                            if (Math.abs(finalDiffX) > DELETE_THRESHOLD) {
                                // ✅ الحذف - ذهبت بعيداً بما فيه الكفاية
                                performSwipeDelete(position, holder);
                            } else if (Math.abs(finalDiffX) > DELETE_THRESHOLD * RETURN_THRESHOLD) {
                                // ❌ رجعت ولكن مع بعض المسافة
                                // ابقاء البطاقة في مكانها الحالي مؤقتاً
                                animateToPosition(holder, finalDiffX, false);
                            } else {
                                // ❌ رجعت قليلاً جداً
                                animateToPosition(holder, 0, true);
                            }
                            return true;
                        }
                        return false;
                }
                return false;
            }

            // دالة لحساب مسافة السحب مع تأثير مرن
            private float calculateSwipeDistance(float diffX) {
                float distance = Math.abs(diffX);
                if (distance > MAX_SWIPE) {
                    // تأثير مرن عند السحب الزائد
                    return -MAX_SWIPE - (distance - MAX_SWIPE) * 0.3f;
                }
                return diffX; // سالب لأننا نسحب لليسار
            }
        });
    }

    // ⭐ دالة لتحديث التأثيرات أثناء السحب
    private void updateSwipeEffects(ViewHolder holder, float swipeDistance) {
        float progress = Math.abs(swipeDistance) / 400f; // 400 = MAX_SWIPE

        // الشفافية: تتناقص تدريجياً
        float alpha = 1.0f - (progress * 0.6f);
        holder.cardTask.setAlpha(Math.max(alpha, 0.4f));

        // لون الخلفية: يتغير عند اقتراب الحذف
        if (progress > 0.7) {
            holder.cardTask.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.delete_swipe_color));
        } else if (progress > 0.4) {
            holder.cardTask.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.warning_color));
        } else {
            holder.cardTask.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.card_background));
        }

        // إظهار أيقونة الحذف إذا كانت موجودة
        if (holder.iv_delete_hint != null) {
            if (progress > 0.3) {
                holder.iv_delete_hint.setVisibility(View.VISIBLE);
                holder.iv_delete_hint.setAlpha(Math.min(progress * 1.5f, 1.0f));
            } else {
                holder.iv_delete_hint.setVisibility(View.GONE);
            }
        }
    }

    // ⭐ دالة للتحريك إلى موقع معين
    private void animateToPosition(ViewHolder holder, float targetX, boolean springBack) {
        if (springBack) {
            // ارتداد إلى الصفر مع تأثير زنبركي
            holder.cardTask.animate()
                    .translationX(targetX)
                    .alpha(1.0f)
                    .setDuration(400)
                    .setInterpolator(new OvershootInterpolator(0.8f))
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            holder.cardTask.setCardBackgroundColor(
                                    ContextCompat.getColor(context, R.color.card_background));
                        }
                    })
                    .start();
        } else {
            // تحريك سلس إلى الموقع
            holder.cardTask.animate()
                    .translationX(targetX)
                    .setDuration(300)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            // بعد التوقف، ارتداد بسيط إلى الصفر
                            holder.cardTask.animate()
                                    .translationX(0)
                                    .alpha(1.0f)
                                    .setDuration(200)
                                    .start();
                        }
                    })
                    .start();
        }

        // إخفاء أيقونة الحذف
        if (holder.iv_delete_hint != null) {
            holder.iv_delete_hint.animate()
                    .alpha(0f)
                    .setDuration(200)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            holder.iv_delete_hint.setVisibility(View.GONE);
                        }
                    })
                    .start();
        }
    }

    // ⭐ إظهار رسالة توجيهية
    private void showDeleteHint() {
        if (deleteToast != null) {
            deleteToast.cancel();
        }
        deleteToast = Toast.makeText(context, "استمر في السحب لحذف المهمة", Toast.LENGTH_SHORT);
        deleteToast.show();
    }

    // ⭐ إعادة البطاقة لوضعها الطبيعي
    private void resetCard(ViewHolder holder) {
        holder.cardTask.animate()
                .translationX(0)
                .alpha(1.0f)
                .setDuration(300)
                .start();

        holder.cardTask.setCardBackgroundColor(
                ContextCompat.getColor(context, R.color.card_background));

        if (deleteToast != null) {
            deleteToast.cancel();
            deleteToast = null;
        }
    }

    // ⭐ تنفيذ الحذف بالسحب
    private void performSwipeDelete(int position, ViewHolder holder) {
        Tesk taskToDelete = contactsList.get(position);
        pendingDeleteTask = taskToDelete;
        pendingDeletePosition = position;

        // تأثير اختفاء البطاقة
        holder.cardTask.animate()
                .translationX(-1000) // تختفي بعيدًا لليسار
                .alpha(0.0f)
                .setDuration(400)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        // إخفاء البطاقة مؤقتًا (لا نحذفها بعد)
                        holder.itemView.setVisibility(View.GONE);
                    }
                })
                .start();

        // عرض رسالة Undo
        showUndoSnackbar(taskToDelete, position);
    }

    // ⭐ عرض رسالة التراجع
    private void showUndoSnackbar(Tesk deletedTask, int position) {
        // إنشاء Snackbar مخصص
        View snackbarView = LayoutInflater.from(context)
                .inflate(R.layout.undo_snackbar, null);

        TextView tvMessage = snackbarView.findViewById(R.id.tv_message);
        Button btnUndo = snackbarView.findViewById(R.id.btn_undo);

        tvMessage.setText("تم حذف: " + deletedTask.getTitle());

        showCustomUndoView(snackbarView, deletedTask, position);



    }


    // ⭐ عرض عرض مخصص للـ Undo
    private void showCustomUndoView(View undoView, final Tesk deletedTask, final int position) {
        if (context instanceof MainActivity) {
            MainActivity activity = (MainActivity) context;

            // إضافة العرض إلى نهاية الشاشة
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM);

            params.setMargins(16, 0, 16, 100); // هامش من الأسفل

            undoView.setLayoutParams(params);
            undoView.setVisibility(View.VISIBLE);

            // إضافة التأثير
            undoView.setAlpha(0f);
            undoView.setTranslationY(100);

            // إضافة إلى الـ root view
            ViewGroup rootView = (ViewGroup) activity.getRootViewForSnackbar();
            rootView.addView(undoView);

            // تأثير الظهور
            undoView.animate()
                    .alpha(1f)
                    .translationY(0)
                    .setDuration(300)
                    .start();

            // زر التراجع
            Button btnUndo = undoView.findViewById(R.id.btn_undo);
            btnUndo.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    undoDelete(position);
                    removeCustomUndoView(undoView);
                }
            });

            // تلقائي الإخفاء بعد 5 ثواني
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (undoView.getParent() != null) {
                        removeCustomUndoView(undoView);
                        completeDelete();
                    }
                }
            }, 5000); // 5 ثواني
        }
    }

    // ⭐ إزالة عرض الـ Undo
    private void removeCustomUndoView(View undoView) {
        if (undoView.getParent() != null) {
            // تأثير الاختفاء
            undoView.animate()
                    .alpha(0f)
                    .translationY(100)
                    .setDuration(300)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            ((ViewGroup) undoView.getParent()).removeView(undoView);
                        }
                    })
                    .start();
        }
    }

    // ⭐ التراجع عن الحذف
    // ⭐ التراجع عن الحذف
    private void undoDelete(int position) {
        if (pendingDeleteTask != null && pendingDeletePosition >= 0) {
            // إعادة إظهار البطاقة
            notifyItemChanged(pendingDeletePosition);

            // ⭐ الحصول على الـ RecyclerView من السياق
            if (context instanceof MainActivity) {
                MainActivity activity = (MainActivity) context;
                RecyclerView rvTasks = activity.getRecyclerView();

                if (rvTasks != null) {
                    ViewHolder holder = (ViewHolder) rvTasks.findViewHolderForAdapterPosition(pendingDeletePosition);
                    if (holder != null) {
                        holder.itemView.setVisibility(View.VISIBLE);
                        holder.cardTask.setAlpha(0f);
                        holder.cardTask.setTranslationX(-1000);

                        holder.cardTask.animate()
                                .translationX(0)
                                .alpha(1.0f)
                                .setDuration(500)
                                .setInterpolator(new OvershootInterpolator())
                                .start();
                    }
                }
            }

            pendingDeleteTask = null;
            pendingDeletePosition = -1;

            Toast.makeText(context, "تم التراجع عن الحذف", Toast.LENGTH_SHORT).show();
        }
    }

    // ⭐ إكمال الحذف بعد انتهاء الوقت
    // ⭐ إكمال الحذف بعد انتهاء الوقت
    // ⭐ إكمال الحذف بعد انتهاء الوقت
    // ⭐ إكمال الحذف بعد انتهاء الوقت
    private void completeDelete() {
        if (pendingDeleteTask != null) {
            final int deletePosition = pendingDeletePosition;

            // حفظ البيانات لحذفها
            final Tesk taskToDelete = pendingDeleteTask;

            // حذف من قاعدة البيانات
            boolean deletedFromDB = dataBace.deleteTask(taskToDelete.getId());

            if (deletedFromDB) {
                // حذف من القائمة
                if (deletePosition >= 0 && deletePosition < contactsList.size()) {
                    // تأكد أن العنصر في هذا الموضع هو نفسه الذي نريد حذفه
                    if (contactsList.get(deletePosition).getId() == taskToDelete.getId()) {
                        contactsList.remove(deletePosition);

                        // استخدم notifyItemRemoved بدلاً من notifyDataSetChanged
                        notifyItemRemoved(deletePosition);

                        // ⭐ تحديث المواضيع بعد الحذف
                        notifyItemRangeChanged(deletePosition, contactsList.size() - deletePosition);

                        // ⭐ إعادة حساب الإحصائيات
                        if (context instanceof MainActivity) {
                            ((MainActivity) context).updateStatistics();
                        }

                        Toast.makeText(context, "تم حذف المهمة نهائياً", Toast.LENGTH_SHORT).show();
                    } else {
                        // إذا تغير الموقع، قم بإعادة تحميل كامل
                        loadAllTasksFromDatabase();
                    }
                }
            } else {
                Toast.makeText(context, "خطأ في حذف المهمة", Toast.LENGTH_SHORT).show();
            }

            pendingDeleteTask = null;
            pendingDeletePosition = -1;
        }
    }

    // ⭐ دالة لإعادة تحميل كافة المهام من قاعدة البيانات
    private void loadAllTasksFromDatabase() {
        if (dataBace != null && context != null) {
            List<Tesk> newList = dataBace.getAllTasks();
            if (newList != null) {
                contactsList.clear();
                contactsList.addAll(newList);
                notifyDataSetChanged();
            }
        }
    }

    // ⭐ دالة مبسطة للتراجع عن الحذف
    private void undoDeleteSimple(int position) {
        if (pendingDeleteTask != null && pendingDeletePosition >= 0) {
            // إعادة إظهار البطاقة بتأثير
            if (pendingDeletePosition < contactsList.size()) {
                // البحث عن ViewHolder
                RecyclerView recyclerView = ((MainActivity) context).getRecyclerView();
                if (recyclerView != null) {
                    ViewHolder holder = (ViewHolder) recyclerView
                            .findViewHolderForAdapterPosition(pendingDeletePosition);

                    if (holder != null) {
                        holder.itemView.setVisibility(View.VISIBLE);

                        // تأثير إعادة الظهور
                        holder.cardTask.setAlpha(0f);
                        holder.cardTask.setTranslationX(-300);

                        holder.cardTask.animate()
                                .translationX(0)
                                .alpha(1.0f)
                                .setDuration(500)
                                .setInterpolator(new OvershootInterpolator())
                                .start();

                        holder.cardTask.setCardBackgroundColor(
                                ContextCompat.getColor(context, R.color.card_background));
                    } else {
                        // إذا لم يتم العثور على ViewHolder، أعد تحميل البيانات
                        notifyDataSetChanged();
                    }
                }
            }

            pendingDeleteTask = null;
            pendingDeletePosition = -1;

            Toast.makeText(context, "تم التراجع عن الحذف", Toast.LENGTH_SHORT).show();
        }
    }



    // ⭐ إظهار مؤشر السحب عند لمس البطاقة
    private void showSwipeHint(ViewHolder holder) {
        if (holder.iv_swipe_hint.getVisibility() != View.VISIBLE) {
            holder.iv_swipe_hint.setVisibility(View.VISIBLE);
            holder.iv_swipe_hint.setAlpha(0f);
            holder.iv_swipe_hint.animate()
                    .alpha(0.5f)
                    .setDuration(300)
                    .start();

            // إخفاء تلقائي بعد ثانيتين
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    hideSwipeHint(holder);
                }
            }, 2000);
        }
    }

    // ⭐ إخفاء مؤشر السحب
    private void hideSwipeHint(ViewHolder holder) {
        holder.iv_swipe_hint.animate()
                .alpha(0f)
                .setDuration(300)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        holder.iv_swipe_hint.setVisibility(View.GONE);
                    }
                })
                .start();
    }

    // ⭐ تحديث شريط التقدم أثناء السحب
    private void updateSwipeProgress(ViewHolder holder, float swipeDistance, float maxDistance) {
        float progress = (Math.abs(swipeDistance) / maxDistance) * 100;
        holder.progress_swipe.setProgress((int) progress);

        if (progress > 10 && holder.progress_swipe.getVisibility() != View.VISIBLE) {
            holder.progress_swipe.setVisibility(View.VISIBLE);
            holder.progress_swipe.setAlpha(0f);
            holder.progress_swipe.animate().alpha(1f).setDuration(200).start();
        } else if (progress <= 10 && holder.progress_swipe.getVisibility() == View.VISIBLE) {
            holder.progress_swipe.animate().alpha(0f).setDuration(200)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            holder.progress_swipe.setVisibility(View.GONE);
                        }
                    }).start();
        }
    }







    @Override
    public int getItemCount() {
        return contactsList != null ? contactsList.size() : 0;
    }
}