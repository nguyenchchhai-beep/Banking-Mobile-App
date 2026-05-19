// SignIn.java
package com.bank.izbank.Sign;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import com.bank.izbank.Bill.Bill;
import com.bank.izbank.Credit.Credit;
import com.bank.izbank.Job.Job;
import com.bank.izbank.MainScreen.AdminPanelActivity;
import com.bank.izbank.splashScreen.splashScreen;
import com.bank.izbank.R;
import com.bank.izbank.UserInfo.Address;
import com.bank.izbank.UserInfo.BankAccount;
import com.bank.izbank.UserInfo.CreditCard;
import com.bank.izbank.UserInfo.History;
import com.bank.izbank.UserInfo.User;
import com.parse.FindCallback;
import com.parse.GetDataCallback;
import com.parse.LogInCallback;
import com.parse.ParseException;
import com.parse.ParseFile;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.ParseUser;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Stack;

public class SignIn extends AppCompatActivity {
    private EditText userName, userPass;
    public static User mainUser;
    // public static ArrayList<User> allUsers; // Đã chuyển vào AdminPanelActivity
    private String billType;
    private String billAmount;
    private String billDate;
    private ArrayList<Bill> bills;
    private ArrayList<BankAccount> bankAccounts;
    private Stack<History> history;
    private ArrayList<CreditCard> creditCards;
    private String bankCash, bankAccountNo;
    private String cardNo, cardLimit;
    private Intent intent;
    private ArrayList<Credit> credits;
    private String creditAmount;
    private String creditInstallment;
    private String creditInterestRate;
    private String creditPayAmount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_in);//load screen
        userName = findViewById(R.id.edittext_id_number_sign_in);
        userPass = findViewById(R.id.edittext_user_password_sign_in);

    }

    public void signUp(View view) {
        Intent signUp = new Intent(SignIn.this, SignUpActivity.class);
        startActivity(signUp);
    }

    public void getUserBills() {
        ParseQuery<ParseObject> queryBill = ParseQuery.getQuery("Bill");
        queryBill.whereEqualTo("username", SignIn.mainUser.getId());
        queryBill.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, com.parse.ParseException e) {
                if (e != null) {
                    e.printStackTrace();
                } else {
                    bills = new ArrayList<>();
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");

                    if (objects.size() > 0) {
                        for (ParseObject object : objects) {
                            String billType = object.getString("type");
                            String billAmount = object.getString("amount");
                            String billDate = object.getString("date");

                            try {
                                Date tempdate = sdf.parse(billDate);  // Bắt lỗi ngay đây
                                Bill tempBill = new Bill(billType, Integer.parseInt(billAmount), tempdate);
                                bills.add(tempBill);
                            } catch (java.text.ParseException ex) {
                                ex.printStackTrace();
                                // Nếu lỗi parse thì tạo Bill với ngày hiện tại
                                Bill tempBill = new Bill(billType, Integer.parseInt(billAmount), new Date());
                                bills.add(tempBill);
                            }
                        }
                    }
                    SignIn.mainUser.setUserbills(bills);
                }
            }
        });
    }


    public void getUserCredits() {
        ParseQuery<ParseObject> queryBill = ParseQuery.getQuery("Credit");
        queryBill.whereEqualTo("username", SignIn.mainUser.getId());
        queryBill.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if (e != null) {
                    e.printStackTrace();
                } else {
                    credits = new ArrayList<>();
                    if (objects.size() > 0) {
                        for (ParseObject object : objects) {
                            creditAmount = object.getString("amount");
                            creditInstallment = object.getString("installment");
                            creditInterestRate = object.getString("interestRate");
                            creditPayAmount = object.getString("payAmount");

                            Credit tempCredit = new Credit(Integer.parseInt(creditAmount), Integer.parseInt(creditInstallment),
                                    Integer.parseInt(creditInterestRate), Integer.parseInt(creditPayAmount));

                            credits.add(tempCredit);
                        }
                    }
                    SignIn.mainUser.setCredits(credits);
                }
            }
        });
    }

    public void getCreditCards(User user) {
        ParseQuery<ParseObject> queryBankAccount = ParseQuery.getQuery("CreditCard");
        queryBankAccount.whereEqualTo("userId", user.getId());
        queryBankAccount.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if (e != null) {
                    e.printStackTrace();
                } else {
                    creditCards = new ArrayList<>();
                    if (objects.size() > 0) {
                        for (ParseObject object : objects) {
                            cardNo = object.getString("creditCardNo");
                            cardLimit = object.getString("limit");
                            creditCards.add(new CreditCard(cardNo, Integer.parseInt(cardLimit)));
                        }
                    }
                    user.setCreditcards(creditCards);
                }
            }
        });
    }

    public void getBankAccounts(User user) {
        ParseQuery<ParseObject> queryBankAccount = ParseQuery.getQuery("BankAccount");
        queryBankAccount.whereEqualTo("userId", user.getId());
        queryBankAccount.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if (e != null) {
                    e.printStackTrace();
                } else {
                    bankAccounts = new ArrayList<>();
                    if (objects.size() > 0) {
                        for (ParseObject object : objects) {
                            bankAccountNo = object.getString("accountNo");
                            bankCash = object.getString("cash");

                            int cashValue = 0;
                            try {
                                if (bankCash != null && !bankCash.isEmpty()) {
                                    cashValue = Integer.parseInt(bankCash);
                                }
                            } catch (NumberFormatException ex) {
                                ex.printStackTrace();
                            }

                            bankAccounts.add(new BankAccount(bankAccountNo, cashValue));
                        }
                    }
                    user.setBankAccounts(bankAccounts);
                }
            }
        });
    }


    public void getHistory() {
        ParseQuery<ParseObject> queryBankAccount = ParseQuery.getQuery("History");
        queryBankAccount.whereEqualTo("userId", SignIn.mainUser.getId());
        queryBankAccount.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if (e != null) {
                    e.printStackTrace();
                } else {
                    history = new Stack<>();
                    if (objects.size() > 0) {
                        for (ParseObject object : objects) {
                            String id = object.getString("userId");
                            String process = object.getString("process");
                            java.util.Date date = object.getDate("date");
                            history.push(new History(id, process, date));
                        }
                    }
                    SignIn.mainUser.setHistory(history);
                }
            }
        });
    }

    public void signIn(View view) {
        ParseUser.logInInBackground(userName.getText().toString(), userPass.getText().toString(), new LogInCallback() {
            @Override
            public void done(ParseUser user, ParseException e) {
                if (e != null) {
                    Toast.makeText(getApplicationContext(), e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                } else {
                    // Đăng nhập thành công, lấy UserInfo
                    ParseQuery<ParseObject> query = ParseQuery.getQuery("UserInfo");
                    query.whereEqualTo("username", userName.getText().toString());
                    query.findInBackground(new FindCallback<ParseObject>() {
                        @Override
                        public void done(List<ParseObject> objects, ParseException e) {
                            if (e != null) {
                                e.printStackTrace();
                            } else {
                                if (objects.size() > 0) {
                                    ParseObject object = objects.get(0);

                                    String name = object.getString("userRealName");
                                    String phone = object.getString("phone");
                                    String userId = object.getString("username");
                                    String address_string = object.getString("address");
                                    String[] str = address_string.split(" ");
                                    Address address = new Address(str[0], str[1], Integer.parseInt(str[2]), Integer.parseInt(str[3]), Integer.parseInt(str[4]), str[5], str[6], str[7]);
                                    String jobName = object.getString("job");
                                    String maxCreditAmount = object.getString("maxCreditAmount");
                                    String maxCreditInstallment = object.getString("maxCreditInstallment");
                                    String interestRate = object.getString("interestRate");

                                    Job tempJob = new Job(jobName, maxCreditAmount, maxCreditInstallment, interestRate);

                                    mainUser = new User(name, userId, phone, address, tempJob);

                                    ParseFile parseFile = (ParseFile) object.get("images");
                                    if (parseFile != null) {
                                        parseFile.getDataInBackground(new GetDataCallback() {
                                            @Override
                                            public void done(byte[] data, ParseException e) {
                                                if (data != null && e == null) {
                                                    Bitmap downloadedImage = BitmapFactory.decodeByteArray(data, 0, data.length);
                                                    mainUser.setPhoto(downloadedImage);
                                                }
                                            }
                                        });
                                    }

                                    Toast.makeText(getApplicationContext(), "Welcome " + name, Toast.LENGTH_LONG).show();

                                    // Ở đây gọi hàm lấy bank accounts, và trong callback mới gọi startActivity
                                    getBankAccounts(mainUser, new BankAccountsCallback() {
                                        @Override
                                        public void onSuccess() {
                                            // Các dữ liệu khác bạn có thể load tương tự rồi gọi ở đây hoặc tương tự cách này
                                            getCreditCards(mainUser);
                                            getHistory();
                                            getUserBills();
                                            getUserCredits();

                                            // Lấy role từ ParseUser
                                            String role = user.getString("role");

                                            Intent intent;
                                            if ("staff".equals(role)) {
                                                intent = new Intent(SignIn.this, AdminPanelActivity.class);
                                            } else {
                                                intent = new Intent(SignIn.this, splashScreen.class);
                                            }

                                            startActivity(intent);
                                            finish();
                                        }

                                        @Override
                                        public void onFailure() {
                                            Toast.makeText(getApplicationContext(), "Failed to load bank accounts", Toast.LENGTH_LONG).show();
                                        }
                                    });

                                }
                            }
                        }
                    });
                }
            }
        });
    }

    // Tạo interface callback cho việc load bank accounts
    public interface BankAccountsCallback {
        void onSuccess();
        void onFailure();
    }

    // Chỉnh sửa lại getBankAccounts để nhận callback
    public void getBankAccounts(User user, BankAccountsCallback callback) {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("BankAccount");
        query.whereEqualTo("userId", user.getId());
        query.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if (e != null) {
                    e.printStackTrace();
                    callback.onFailure();
                } else {
                    List<BankAccount> bankAccounts = new ArrayList<>();
                    for (ParseObject object : objects) {
                        String accountNo = object.getString("accountNo");
                        int cash = object.getInt("cash");
                        BankAccount bankAccount = new BankAccount(accountNo, cash);
                        bankAccounts.add(bankAccount);
                    }
                    mainUser.setBankAccounts(new ArrayList<>(bankAccounts));
                    callback.onSuccess();
                }
            }
        });
    }


}