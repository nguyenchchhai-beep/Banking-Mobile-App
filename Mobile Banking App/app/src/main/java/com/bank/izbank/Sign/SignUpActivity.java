package com.bank.izbank.Sign;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;


import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;


import com.bank.izbank.Job.Contractor;
import com.bank.izbank.Job.Doctor;
import com.bank.izbank.Job.Driver;
import com.bank.izbank.Job.Engineer;
import com.bank.izbank.Job.Entrepreneur;
import com.bank.izbank.Job.Farmer;
import com.bank.izbank.Job.Job;
import com.bank.izbank.Job.Police;
import com.bank.izbank.Job.Soldier;
import com.bank.izbank.Job.Sportsman;
import com.bank.izbank.Job.Student;
import com.bank.izbank.Job.Teacher;
import com.bank.izbank.Job.Waiter;
import com.bank.izbank.Job.Worker;
import com.bank.izbank.MainScreen.AdminPanelActivity;
import com.bank.izbank.MainScreen.MainScreenActivity;
import com.bank.izbank.R;
import com.bank.izbank.UserInfo.Address;
import com.bank.izbank.UserInfo.User;
import com.parse.FindCallback;
import com.parse.ParseACL;
import com.parse.ParseException;
import com.parse.ParseFile;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.ParseUser;
import com.parse.SaveCallback;
import com.parse.SignUpCallback;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static com.bank.izbank.Sign.SignIn.mainUser;

public class SignUpActivity extends AppCompatActivity {
    private Bitmap cccdBitmap;
    private EditText userEmailText;
    private boolean isFaceMatched = false; // Mặc định false
    private File cccdFile;
    private EditText userNameText , userPassText ,userIdText,userPhoneText;
    private Spinner spinner;
    private ArrayAdapter<String> jobArrayAdapter;
    private String [] jobs;
    private Job [] defaultJobs;
    public Job tempJob ;
    public String job;
    private ImageView imageView;
    private Address newAddress;
    private File selfieFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);
        userNameText = findViewById(R.id.edittext_id_name_sign_up);
        userPassText = findViewById(R.id.edittext_user_password_sign_up);
        userIdText = findViewById(R.id.edittext_id_number_sign_up);
        userPhoneText = findViewById(R.id.edittext_phone_sign_up);
        userEmailText = findViewById(R.id.edittext_email_sign_up);
        spinner = findViewById(R.id.jobSpinner);
        imageView = findViewById(R.id.cccd_preview);
        defineJobSpinner();
    }

    private File createImageFile(String prefix) throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = prefix + timeStamp;
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }


    private void callFaceMatchApi(File idCardImage, File selfieImage) {
        // Kiểm tra file tồn tại
        if (idCardImage == null || selfieImage == null || !idCardImage.exists() || !selfieImage.exists()) {
            Log.e("FACE_MATCH", "Ảnh CCCD hoặc Selfie không tồn tại.");
            Toast.makeText(getApplicationContext(), "Ảnh CCCD hoặc ảnh selfie không tồn tại.", Toast.LENGTH_SHORT).show();
            return;
        }

        OkHttpClient client = new OkHttpClient();

        // Tạo multipart request
        RequestBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file[]", idCardImage.getName(),
                        RequestBody.create(idCardImage, MediaType.parse("image/jpeg")))
                .addFormDataPart("file[]", selfieImage.getName(),
                        RequestBody.create(selfieImage, MediaType.parse("image/jpeg")))
                .build();

        // Gửi request
        Request request = new Request.Builder()
                .url("https://api.fpt.ai/dmp/checkface/v1")
                .addHeader("api-key", "rr8yX2G2G8xalq21LHiZSKMMwJcVTny1")
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                e.printStackTrace();
                runOnUiThread(() ->
                        Toast.makeText(getApplicationContext(), "Lỗi gọi API đối sánh khuôn mặt", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (!response.isSuccessful()) {
                    runOnUiThread(() -> {
                        Toast.makeText(SignUpActivity.this, "API FaceMatch lỗi, code: " + response.code(), Toast.LENGTH_SHORT).show();
                    });
                    return;
                }

                String jsonStr = response.body().string();
                try {
                    JSONObject json = new JSONObject(jsonStr);
                    String code = json.optString("code");

                    // Kiểm tra code trả về (theo API là "200" nếu thành công)
                    if (!"200".equals(code)) {
                        final String msg = json.optString("message", "Lỗi không rõ");
                        Log.e("FACE_MATCH_ERROR", "Code: " + code + ", Message: " + msg);
                        runOnUiThread(() -> {
                            new AlertDialog.Builder(SignUpActivity.this)
                                    .setTitle("FaceMatch Lỗi: " + code)
                                    .setMessage(msg)
                                    .setPositiveButton("OK", null)
                                    .show();
                        });
                        return;
                    }

                    JSONObject data = json.optJSONObject("data");
                    if (data == null) {
                        runOnUiThread(() -> {
                            Toast.makeText(SignUpActivity.this, "Dữ liệu FaceMatch không hợp lệ", Toast.LENGTH_SHORT).show();
                        });
                        return;
                    }

                    boolean isMatch = data.optBoolean("isMatch", false);
                    double similarity = data.optDouble("similarity", 0.0);

                    runOnUiThread(() -> {
                        if (isMatch && similarity > 90.0) { // Tùy bạn đặt ngưỡng so sánh
                            Toast.makeText(SignUpActivity.this, "FaceMatch thành công, độ tương đồng: " + similarity, Toast.LENGTH_LONG).show();
                            isFaceMatched = true;  // <-- Thêm dòng này
                        } else {
                            new AlertDialog.Builder(SignUpActivity.this)
                                    .setTitle("FaceMatch không khớp")
                                    .setMessage("Độ tương đồng thấp: " + similarity)
                                    .setPositiveButton("OK", null)
                                    .show();
                            isFaceMatched = false;  // Có thể reset lại biến này nếu muốn
                        }
                    });


                } catch (JSONException e) {
                    e.printStackTrace();
                    runOnUiThread(() -> {
                        Toast.makeText(SignUpActivity.this, "Lỗi phân tích dữ liệu FaceMatch", Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }



    public static final int REQUEST_SELFIE_PICK = 103;

    public void uploadSelfie(View view) {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, REQUEST_SELFIE_PICK);
    }


    public static final int REQUEST_IMAGE_PICK = 1;

    public void pickImage(View view) {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, REQUEST_IMAGE_PICK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_IMAGE_PICK && resultCode == RESULT_OK && data != null) {
            // Reset lại trạng thái face match vì ảnh mới được chọn
            isFaceMatched = false;

            Uri imageUri = data.getData();
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
                imageView.setImageBitmap(bitmap);
                cccdBitmap = bitmap;
                cccdFile = createTempFileFromBitmap(bitmap, "cccd_");
                callFptAiEkycApi(bitmap);
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else if (requestCode == REQUEST_SELFIE_PICK && resultCode == RESULT_OK && data != null) {
            // Reset lại trạng thái face match vì ảnh mới được chọn
            isFaceMatched = false;

            Uri imageUri = data.getData();
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
                selfieFile = createTempFileFromBitmap(bitmap, "selfie_");
                if (cccdFile != null) {
                    callFaceMatchApi(cccdFile, selfieFile);
                } else {
                    Toast.makeText(this, "Vui lòng chọn ảnh CCCD trước", Toast.LENGTH_SHORT).show();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }


    private File createTempFileFromBitmap(Bitmap bitmap, String prefix) throws IOException {
        File file = createImageFile(prefix);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, bos);
        byte[] bitmapData = bos.toByteArray();

        java.io.FileOutputStream fos = new java.io.FileOutputStream(file);
        fos.write(bitmapData);
        fos.flush();
        fos.close();

        return file;
    }



    private void callFptAiEkycApi(Bitmap bitmap) {
        OkHttpClient client = new OkHttpClient();
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream);
        byte[] imageData = stream.toByteArray();

        RequestBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("image", "cccd.jpg", RequestBody.create(imageData, MediaType.parse("image/jpeg")))
                .build();

        Request request = new Request.Builder()
                .url("https://api.fpt.ai/vision/idr/vnm")
                .addHeader("api-key", "rr8yX2G2G8xalq21LHiZSKMMwJcVTny1")
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(getApplicationContext(), "FPT API lỗi", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    runOnUiThread(() ->
                            Toast.makeText(getApplicationContext(), "API Error: " + response.code(), Toast.LENGTH_SHORT).show());
                    return;
                }

                String responseData = response.body().string();
                Log.d("API_EKYC_RESPONSE", responseData);  // Gợi ý: log kết quả để debug

                try {
                    JSONObject json = new JSONObject(responseData);

                    // data là một mảng
                    JSONArray dataArray = json.getJSONArray("data");

                    if (dataArray.length() > 0) {
                        JSONObject dataObject = dataArray.getJSONObject(0);
                        String id = dataObject.getString("id");
                        String name = dataObject.getString("name");

                        runOnUiThread(() -> {
                            userIdText.setText(id);
                            userNameText.setText(name);
                        });
                    } else {
                        runOnUiThread(() ->
                                Toast.makeText(getApplicationContext(), "Không nhận diện được dữ liệu từ ảnh CCCD.", Toast.LENGTH_SHORT).show());
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                    runOnUiThread(() ->
                            Toast.makeText(getApplicationContext(), "Lỗi xử lý dữ liệu JSON", Toast.LENGTH_SHORT).show());
                }
            }
        });
    }

    public void defineJobSpinner(){
        defaultJobs = new Job[]{new Contractor(),new Doctor(),new Driver(),new Engineer(),new Entrepreneur(),
                new Farmer(),new Police(),new Soldier(),new Sportsman(),new Student(),new Teacher(),new Waiter(),new Worker()};
        jobs = new String[] {"Contractor","Doctor","Driver","Engineer","Entrepreneur","Farmer","Police","Soldier",
                "Sportsman","Student","Teacher","Waiter","Worker"};
        jobArrayAdapter = new ArrayAdapter(this,R.layout.support_simple_spinner_dropdown_item,jobs);
        spinner.setAdapter(jobArrayAdapter);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                job = adapterView.getSelectedItem().toString();
            }
            @Override public void onNothingSelected(AdapterView<?> adapterView) {}
        });
    }

    public void signUp(View view) {
        // --- Bắt đầu phần kiểm tra đầu vào và điều kiện đăng ký ---
        if (!isFaceMatched) {
            Toast.makeText(getApplicationContext(), "Không thể đăng ký vì khuôn mặt không khớp với CCCD!", Toast.LENGTH_LONG).show();
            return;
        }

        String email = userEmailText.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(getApplicationContext(), "Email không hợp lệ!", Toast.LENGTH_LONG).show();
            return;
        }

        String userName = userNameText.getText().toString().trim();
        String password = userPassText.getText().toString().trim();
        String idNumber = userIdText.getText().toString().trim();
        String phoneNumber = userPhoneText.getText().toString().trim();

        if (userName.isEmpty() || password.isEmpty() || idNumber.isEmpty() || phoneNumber.isEmpty()) {
            Toast.makeText(getApplicationContext(), "Vui lòng điền đầy đủ thông tin bắt buộc!", Toast.LENGTH_LONG).show();
            return;
        }

        if (newAddress == null) {
            Toast.makeText(getApplicationContext(), "Vui lòng nhập địa chỉ của bạn.", Toast.LENGTH_LONG).show();
            return;
        }
        // --- Kết thúc phần kiểm tra đầu vào và điều kiện đăng ký ---

        ParseQuery<ParseObject> query = ParseQuery.getQuery("UserInfo");
        query.whereEqualTo("username", idNumber);
        query.findInBackground((objects, e) -> {
            if (e == null) {
                if (objects.size() > 0) {
                    Toast.makeText(getApplicationContext(), "ID này đã được sử dụng, vui lòng dùng ID khác.", Toast.LENGTH_LONG).show();
                } else {
                    mainUser = new User(
                            userName,
                            idNumber,
                            password,
                            phoneNumber,
                            newAddress,
                            email
                    );

                    ParseUser parseUser = new ParseUser();
                    parseUser.setUsername(mainUser.getId());
                    parseUser.setPassword(mainUser.getPass());
                    parseUser.setEmail(email);
                    parseUser.put("role", "customer");

                    parseUser.signUpInBackground(e2 -> {
                        if (e2 != null) {
                            Log.e("ParseSignUpError", "Error signing up ParseUser: " + e2.getMessage());
                            Toast.makeText(getApplicationContext(), "Lỗi đăng ký: " + e2.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(getApplicationContext(), "Đăng ký thành công!", Toast.LENGTH_SHORT).show();

                            ParseUser currentUser = ParseUser.getCurrentUser();
                            if (currentUser != null) {
                                ParseACL acl = new ParseACL();
                                acl.setPublicReadAccess(true);
                                acl.setPublicWriteAccess(true);
                                ParseObject userInfoObject = new ParseObject("UserInfo");
                                userInfoObject.setACL(acl);
                                userInfoObject.put("userRealName", mainUser.getName());
                                userInfoObject.put("phone", mainUser.getPhoneNumber());
                                userInfoObject.put("address", mainUser.addressWrite());
                                userInfoObject.put("username", mainUser.getId());
                                userInfoObject.put("email", email);
                                userInfoObject.setACL(acl); // ✅ gán ACL đã sửa

                                for (Job x : defaultJobs) {
                                    if (x.getName().equals(job)) {
                                        tempJob = x;
                                        break;
                                    }
                                }
                                mainUser.setJob(tempJob);
                                userInfoObject.put("job", tempJob.getName());
                                userInfoObject.put("maxCreditAmount", tempJob.getMaxCreditAmount());
                                userInfoObject.put("maxCreditInstallment", tempJob.getMaxCreditInstallment());
                                userInfoObject.put("interestRate", tempJob.getInterestRate());

                                userInfoObject.saveInBackground(e3 -> {
                                    if (e3 != null) {
                                        Log.e("UserInfoSaveError", "Error saving UserInfo: " + e3.getMessage());
                                        Toast.makeText(getApplicationContext(), "Lỗi lưu thông tin cá nhân: " + e3.getLocalizedMessage(), Toast.LENGTH_LONG).show();

                                        currentUser.deleteInBackground(deleteError -> {
                                            if (deleteError != null) {
                                                Log.e("DeleteUserError", "Error deleting incomplete user: " + deleteError.getMessage());
                                            }
                                        });
                                    } else {
                                        Toast.makeText(getApplicationContext(), "Đăng ký tài khoản hoàn tất!", Toast.LENGTH_SHORT).show();
                                        Intent intent = new Intent(getApplicationContext(), MainScreenActivity.class);
                                        startActivity(intent);
                                        finish();
                                    }
                                });
                            } else {
                                Toast.makeText(getApplicationContext(), "Lỗi: Không thể lấy thông tin người dùng sau khi đăng ký.", Toast.LENGTH_LONG).show();
                                ParseUser.logOut();
                            }
                        }
                    });
                }
            } else {
                Log.e("ParseQueryError", "Error checking ID Number: " + e.getMessage());
                Toast.makeText(getApplicationContext(), "Lỗi khi kiểm tra ID Number: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }





    public void createAddress(View v){
        AlertDialog.Builder ad = new AlertDialog.Builder(this);
        ad.setTitle("Address");
        ad.setIcon(R.drawable.ic_address);
        View dialogView = getLayoutInflater().inflate(R.layout.settings_address_popup, null);
        ad.setView(dialogView);
        ad.setPositiveButton("CONTINUE", (dialog, which) -> {
            TextView street = dialogView.findViewById(R.id.setting_address_street);
            TextView blockNo = dialogView.findViewById(R.id.setting_address_block);
            TextView floor = dialogView.findViewById(R.id.setting_address_floor);
            TextView houseNo = dialogView.findViewById(R.id.setting_address_house);
            TextView country = dialogView.findViewById(R.id.setting_address_country);
            TextView neighborhood = dialogView.findViewById(R.id.setting_address_neigh);
            TextView town = dialogView.findViewById(R.id.setting_address_town);
            TextView state = dialogView.findViewById(R.id.setting_address_state);
            if (street.getText() != null && neighborhood.getText() != null && blockNo.getText() != null &&
                    floor.getText() != null && houseNo.getText() != null && town.getText() != null &&
                    state.getText() != null && country.getText() != null) {
                newAddress = new Address(
                        street.getText().toString(),
                        neighborhood.getText().toString(),
                        Integer.parseInt(blockNo.getText().toString()),
                        Integer.parseInt(floor.getText().toString()),
                        Integer.parseInt(houseNo.getText().toString()),
                        town.getText().toString(),
                        state.getText().toString(),
                        country.getText().toString()
                );
            } else {
                Toast.makeText(getApplicationContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
            }
        });
        ad.setNegativeButton("Cancel", (dialog, which) ->
                Toast.makeText(getApplicationContext(), "Canceled", Toast.LENGTH_SHORT).show());
        ad.create().show();
    }
    @Override
    public void onBackPressed() {
        ParseUser currentUser = ParseUser.getCurrentUser();
        if (currentUser != null && "staff".equals(currentUser.getString("role"))) {
            // Nếu là admin, cho quay về AdminPanel
            Intent intent = new Intent(SignUpActivity.this, AdminPanelActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        } else {
            super.onBackPressed();
        }
    }


}

