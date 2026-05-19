// AdminPanelActivity.java
package com.bank.izbank.MainScreen;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.bank.izbank.Adapters.HistoryAdapter;
import com.bank.izbank.Adapters.UserAdapter;
import com.bank.izbank.Job.Job;
import com.bank.izbank.R;
import com.bank.izbank.Sign.SignIn;
import com.bank.izbank.Sign.SignUpActivity;
import com.bank.izbank.UserInfo.Address;
import com.bank.izbank.UserInfo.History;
import com.bank.izbank.UserInfo.User;
import com.parse.FindCallback;
import com.parse.GetDataCallback;
import com.parse.LogOutCallback;
import com.parse.ParseException;
import com.parse.ParseFile;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.ParseUser;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Stack;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.bank.izbank.Sign.SignIn.mainUser;

public class AdminPanelActivity extends AppCompatActivity {
    ImageView imgSendBill;
    private LinearLayout linear_layout_history, linear_layout_logout;
    RecyclerView recyclerViewHistory;
    private ImageView btnAddUser;
    private HistoryAdapter historyAdapter;
    private TextView date;
    boolean flag = true;
    private RecyclerView recyclerViewUser;
    private UserAdapter userAdapter;
    private ArrayList<User> allUsers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_admin_panel);  // Gọi trước tiên
        imgSendBill = findViewById(R.id.img_send_bill); // ID trong layout activity_admin_panel.xml

        imgSendBill.setOnClickListener(v -> {
            showSendBillDialog();
        });
        LinearLayout btnRequest = findViewById(R.id.linear_layout_request); // Rồi mới findViewById

        btnRequest.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(AdminPanelActivity.this, RequestApprovalActivity.class);
                startActivity(intent);
            }
        });
        ImageView btnAddUser = findViewById(R.id.btnAddUser); // ImageView thay vì Button

        btnAddUser.setOnClickListener(v -> {
            Intent intent = new Intent(AdminPanelActivity.this, SignUpActivity.class);
            startActivity(intent);
        });


        define();
        recyclerViewUser.setHasFixedSize(true);
        recyclerViewUser.setLayoutManager(new LinearLayoutManager(getApplicationContext()));

        fetchAllUsers(); // Gọi phương thức lấy dữ liệu



        setDate();
        click();
    }


    public void define() {
        linear_layout_history = findViewById(R.id.linear_layout_history);
        date = findViewById(R.id.text_view_date_admin);
        recyclerViewUser = findViewById(R.id.recyclerview_user);
    }
    private TextView textViewUserId;

    public void click() {
            linear_layout_history.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    AlertDialog.Builder history_popup = new AlertDialog.Builder(AdminPanelActivity.this);
                    history_popup.setTitle("HISTORY");

                    LayoutInflater inflater = getLayoutInflater();
                    View dialogView = inflater.inflate(R.layout.history_popup, null);
                    history_popup.setView(dialogView);

                    recyclerViewHistory = dialogView.findViewById(R.id.history_recycler_view);
                    recyclerViewHistory.setLayoutManager(new LinearLayoutManager(AdminPanelActivity.this));

                    // Tạo mảng chứa lịch sử
                    ArrayList<History> allHistory = new ArrayList<>();

                    // Query dữ liệu từ Parse Server
                    ParseQuery<ParseObject> query = ParseQuery.getQuery("History");
                    query.setLimit(1000); // tăng limit nếu cần

                    query.findInBackground(new FindCallback<ParseObject>() {
                        @Override
                        public void done(List<ParseObject> objects, ParseException e) {
                            if (e != null) {
                                Toast.makeText(AdminPanelActivity.this, "Lỗi tải lịch sử: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                return;
                            }

                            for (ParseObject obj : objects) {
                                // Giả sử History class có các trường: username, action, timestamp, ...
                                String username = obj.getString("userId");
                                String process = obj.getString("process");
                                Date timestamp = obj.getCreatedAt();

                                // Tạo đối tượng History của bạn (bạn phải có class History)
                                History historyItem = new History(username, process, timestamp);

                                allHistory.add(historyItem);
                            }

                            // Tạo adapter sau khi dữ liệu đã load xong
                            historyAdapter = new HistoryAdapter(allHistory, AdminPanelActivity.this, AdminPanelActivity.this);
                            recyclerViewHistory.setAdapter(historyAdapter);
                            historyAdapter.notifyDataSetChanged();
                        }
                    });

                    AlertDialog dialog = history_popup.create();
                    dialog.show();
                }
            });

        }

    public ArrayList<History> stackToArrayList(Stack<History> stack) {
        ArrayList<History> arraylistHistory = new ArrayList<>(stack); // copy nguyên stack sang list

        if (flag) {
            for (int i = 0; i < arraylistHistory.size(); i++) {
                arraylistHistory.get(i).setProcess(arraylistHistory.get(i).getUserId() + ": " + arraylistHistory.get(i).getProcess());
            }
        }

        return arraylistHistory;
    }


    public void setDate() {
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy");
        Date currentTime = Calendar.getInstance().getTime();
        date.setText(format.format(currentTime));
    }

    public void logOut(View view) {
        ParseUser.logOutInBackground(new LogOutCallback() {
            @Override
            public void done(ParseException e) {
                if (e != null) {
                    Toast.makeText(getApplicationContext(), e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                } else {
                    Intent intent = new Intent(getApplicationContext(), SignIn.class);
                    startActivity(intent);
                    finish();
                }
            }
        });
    }
    private void fetchAllUsers() {


        ParseQuery<ParseObject> queryBankAccount = ParseQuery.getQuery("UserInfo");
        queryBankAccount.setLimit(1000);
        queryBankAccount.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if (e != null) {
                    Log.e("FETCH_USERS", "Parse Exception: ", e);
                } else {
                    if (objects.size() > 0) {
                        Log.d("FETCH_USERS", "Số lượng người dùng: " + objects.size());
                        for (ParseObject object : objects) {
                            try {
                                String name = object.getString("userRealName");
                                String phone = object.getString("phone");
                                String userId = object.getString("username");
                                String address_string = object.getString("address");
                                Log.d("FETCH_USERS", "Address raw: " + address_string);

                                String[] str = address_string.split(" ");

                                if (str.length < 8) {
                                    Log.e("FETCH_USERS", "Dữ liệu address không đủ trường, length=" + str.length);
                                    continue; // bỏ qua user này
                                }

                                Address address = new Address(
                                        str[0],
                                        str[1],
                                        Integer.parseInt(str[2]),
                                        Integer.parseInt(str[3]),
                                        Integer.parseInt(str[4]),
                                        str[5],
                                        str[6],
                                        str[7]
                                );

                                String jobName = object.getString("job");
                                String maxCreditAmount = object.getString("maxCreditAmount");
                                String interestRate = object.getString("interestRate");
                                String maxCreditInstallment = object.getString("maxCreditInstallment");
                                Job tempJob = new Job(jobName, maxCreditAmount, maxCreditInstallment, interestRate);
                                User tempUser = new User(name, userId, phone, address, tempJob);

                                ParseFile parseFile = (ParseFile) object.get("images");
                                if (parseFile != null) {
                                    parseFile.getDataInBackground(new GetDataCallback() {
                                        @Override
                                        public void done(byte[] data, ParseException e) {
                                            if (data != null && e == null) {
                                                tempUser.setPhoto(android.graphics.BitmapFactory.decodeByteArray(data, 0, data.length));
                                                if (userAdapter != null) {
                                                    userAdapter.notifyDataSetChanged();
                                                }
                                            }
                                        }
                                    });
                                }
                                allUsers.add(tempUser);
                            } catch (NumberFormatException ex) {
                                Log.e("FETCH_USERS", "Lỗi chuyển đổi số trong address: " + ex.getMessage());
                            } catch (Exception ex) {
                                Log.e("FETCH_USERS", "Lỗi khác: ", ex);
                            }
                        }
                        userAdapter = new UserAdapter(allUsers, AdminPanelActivity.this, user -> {
                            Intent intent = new Intent(AdminPanelActivity.this, EditCustomerActivity.class);
                            intent.putExtra("username", user.getId());
                            startActivity(intent);
                        });
                        recyclerViewUser.setAdapter(userAdapter);
                        userAdapter.notifyDataSetChanged();

                    } else {
                        userAdapter = new UserAdapter(new ArrayList<>(), AdminPanelActivity.this);
                        recyclerViewUser.setAdapter(userAdapter);
                        Toast.makeText(AdminPanelActivity.this, "Không có người dùng nào.", Toast.LENGTH_SHORT).show();
                    }
                }
            }


        });
    }
    ;
    private void showSendBillDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_send_bill, null);
        builder.setView(dialogView);

        Spinner spinnerUser = dialogView.findViewById(R.id.spinner_user);
        Spinner spinnerType = dialogView.findViewById(R.id.spinner_type);
        EditText editAmount = dialogView.findViewById(R.id.edittext_amount);
        EditText editDate = dialogView.findViewById(R.id.edittext_date);
        Button btnSend = dialogView.findViewById(R.id.button_send_bill);

        // 1. Setup spinnerUser với danh sách allUsers
        ArrayAdapter<String> userAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                getUsernamesList(allUsers));
        userAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerUser.setAdapter(userAdapter);

        // 2. Setup spinnerType với các loại hóa đơn
        String[] billTypes = {"Electric", "Gas", "Internet", "Phone", "Water"};
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, billTypes);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(typeAdapter);

        // 3. Thiết lập cho editDate mở DatePicker khi bấm
        editDate.setOnClickListener(v -> {
            final Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(AdminPanelActivity.this,
                    (view, selectedYear, selectedMonth, selectedDay) -> {
                        String pickedDate = String.format("%02d/%02d/%04d", selectedDay, selectedMonth + 1, selectedYear);
                        editDate.setText(pickedDate);
                    }, year, month, day);
            datePickerDialog.show();
        });

        // 4. Tạo AlertDialog để hiển thị
        AlertDialog dialog = builder.create();
        dialog.show();

        // 5. Xử lý nút gửi
        btnSend.setOnClickListener(v -> {
            // Kiểm tra dữ liệu nhập
            if (allUsers.size() == 0) {
                Toast.makeText(this, "Chưa có người dùng nào để gửi hóa đơn!", Toast.LENGTH_SHORT).show();
                return;
            }

            String selectedUserId = allUsers.get(spinnerUser.getSelectedItemPosition()).getId();
            String selectedType = spinnerType.getSelectedItem().toString();
            String amountStr = editAmount.getText().toString().trim();
            String selectedDate = editDate.getText().toString().trim();

            if (amountStr.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập số tiền", Toast.LENGTH_SHORT).show();
                return;
            }
            if (selectedDate.isEmpty()) {
                Toast.makeText(this, "Vui lòng chọn ngày", Toast.LENGTH_SHORT).show();
                return;
            }

            int selectedAmount;
            try {
                selectedAmount = Integer.parseInt(amountStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Số tiền không hợp lệ", Toast.LENGTH_SHORT).show();
                return;
            }

            // Gửi hóa đơn
            sendBillToUser(selectedUserId, selectedType, selectedAmount, selectedDate);

            Toast.makeText(this, "Hóa đơn đã gửi!", Toast.LENGTH_SHORT).show();

            dialog.dismiss();
        });
    }


    private ArrayList<String> getUsernamesList(ArrayList<User> users) {
        ArrayList<String> usernames = new ArrayList<>();
        for (User user : users) {
            usernames.add(user.getName() + " (" + user.getId() + ")");
        }
        return usernames;
    }

    private String getTodayDateString() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        return sdf.format(new Date());
    }
    private void sendBillToUser(String userId, String type, int amount, String dateString) {
        ParseObject billObject = new ParseObject("Bill");
        billObject.put("userId", userId);
        billObject.put("type", type);
        billObject.put("amount", amount);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        try {
            Date date = sdf.parse(dateString);
            billObject.put("date", date);
        } catch (java.text.ParseException e) {
            e.printStackTrace();
            // Gán ngày hiện tại nếu parse lỗi
            billObject.put("date", new Date());
        }

        billObject.saveInBackground(e -> {
            if (e != null) {
                Toast.makeText(this, "Lỗi gửi hóa đơn: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}