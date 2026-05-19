package com.bank.izbank.MainScreen;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bank.izbank.R;
import com.parse.GetCallback;
import com.parse.ParseException;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.ParseUser;

public class EditCustomerActivity extends AppCompatActivity {

    private EditText edtName, edtPhone, edtAddress, edtJob, edtPassword;
    private Button btnSave;
    private String usernameCustomer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_customer);

        usernameCustomer = getIntent().getStringExtra("username");

        edtName = findViewById(R.id.edtName);
        edtPhone = findViewById(R.id.edtPhone);
        edtAddress = findViewById(R.id.edtAddress);
        edtJob = findViewById(R.id.edtJob);
        edtPassword = findViewById(R.id.edtPassword); // Thêm trường mật khẩu
        btnSave = findViewById(R.id.btnSave);

        loadCustomerData(usernameCustomer);

        btnSave.setOnClickListener(v -> saveCustomerData());
    }

    private void loadCustomerData(String username) {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("UserInfo");
        query.whereEqualTo("username", username);
        query.getFirstInBackground((userInfo, e) -> {
            if (e == null && userInfo != null) {
                edtName.setText(userInfo.getString("userRealName"));
                edtPhone.setText(userInfo.getString("phone"));
                edtAddress.setText(userInfo.getString("address"));
                edtJob.setText(userInfo.getString("job"));
            } else {
                Toast.makeText(this, "Không tìm thấy khách hàng hoặc lỗi: " + (e != null ? e.getMessage() : ""), Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void saveCustomerData() {
        String name = edtName.getText().toString().trim();
        String phone = edtPhone.getText().toString().trim();
        String address = edtAddress.getText().toString().trim();
        String job = edtJob.getText().toString().trim();
        String newPassword = edtPassword.getText().toString().trim();

        if (name.isEmpty() || phone.isEmpty() || address.isEmpty() || job.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        // Cập nhật UserInfo
        ParseQuery<ParseObject> queryInfo = ParseQuery.getQuery("UserInfo");
        queryInfo.whereEqualTo("username", usernameCustomer);
        queryInfo.getFirstInBackground((userInfo, e) -> {
            if (e == null && userInfo != null) {
                userInfo.put("userRealName", name);
                userInfo.put("phone", phone);
                userInfo.put("address", address);
                userInfo.put("job", job);

                userInfo.saveInBackground(infoError -> {
                    if (infoError == null) {
                        // Nếu có nhập mật khẩu thì cập nhật ParseUser
                        if (!newPassword.isEmpty()) {
                            updateUserPassword(usernameCustomer, newPassword);
                        } else {
                            Toast.makeText(this, "Cập nhật thành công!", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    } else {
                        Toast.makeText(this, "Lỗi khi cập nhật thông tin: " + infoError.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            } else {
                Toast.makeText(this, "Không tìm thấy người dùng: " + (e != null ? e.getMessage() : ""), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void updateUserPassword(String username, String newPassword) {
        ParseQuery<ParseUser> queryUser = ParseUser.getQuery();
        queryUser.whereEqualTo("username", username);
        queryUser.getFirstInBackground(new GetCallback<ParseUser>() {
            @Override
            public void done(ParseUser user, ParseException e) {
                if (e == null && user != null) {
                    user.setPassword(newPassword);
                    user.saveInBackground(err -> {
                        if (err == null) {
                            Toast.makeText(EditCustomerActivity.this, "Đổi mật khẩu và cập nhật thành công!", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(EditCustomerActivity.this, "Lỗi khi đổi mật khẩu: " + err.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                } else {
                    Toast.makeText(EditCustomerActivity.this, "Không tìm thấy tài khoản người dùng: " + (e != null ? e.getMessage() : ""), Toast.LENGTH_LONG).show();
                }
            }
        });
    }
}
