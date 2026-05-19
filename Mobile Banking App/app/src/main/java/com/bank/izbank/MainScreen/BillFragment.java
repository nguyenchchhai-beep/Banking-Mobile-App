package com.bank.izbank.MainScreen;

import android.content.DialogInterface;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.Bill.Bill;
import com.bank.izbank.Adapters.BillAdapter;
import com.bank.izbank.R;
import com.bank.izbank.Sign.SignIn;
import com.bank.izbank.UserInfo.BankAccount;
import com.bank.izbank.UserInfo.History;
import com.parse.FindCallback;
import com.parse.ParseException;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.ParseUser;
import com.parse.SaveCallback;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static com.bank.izbank.Sign.SignIn.mainUser;
import static com.parse.Parse.getApplicationContext;

public class BillFragment extends Fragment {

    private Toolbar toolbar;
    private RecyclerView recyclerView;
    private BillAdapter billAdapter;
    private List<Bill> billList = new ArrayList<>();

    private List<Bill> list;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_4, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerView_bill);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        billAdapter = new BillAdapter(getContext(), billList, (bill, position) -> {
            showConfirmPayDialog(bill, position);
        });

        recyclerView.setAdapter(billAdapter);

        loadBillsFromParse();


    }



    private void loadBillsFromParse() {
        String username = ParseUser.getCurrentUser().getUsername();

        ParseQuery<ParseObject> query = ParseQuery.getQuery("Bill");
        query.whereEqualTo("userId", username);
        query.findInBackground((bills, e) -> {
            if (e == null) {
                if (bills.size() == 0) {
                    Log.d("BillFragment", "No bills found for this user: " + username);
                } else {
                    Log.d("BillFragment", "Bills found: " + bills.size());
                }
                billList.clear();
                for (ParseObject obj : bills) {
                    String type = obj.getString("type");
                    int amount = obj.getInt("amount"); // Lấy kiểu int trực tiếp
                    Date date = obj.getDate("date");
                    billList.add(new Bill(type, amount, date));
                }
                billAdapter.notifyDataSetChanged();
            } else {
                Toast.makeText(getContext(), "Lỗi tải bill: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("BillFragment", "Error loading bills", e);
            }
        });
    }


    private void showChooseAccountDialog(Bill bill, int position) {
        if (mainUser.getBankAccounts().isEmpty()) {
            Toast.makeText(getContext(), "You have no bank accounts", Toast.LENGTH_LONG).show();
            return;
        }

        // Chuẩn bị mảng tên tài khoản hoặc số tài khoản hiển thị
        String[] accountNames = new String[mainUser.getBankAccounts().size()];
        for (int i = 0; i < mainUser.getBankAccounts().size(); i++) {
            BankAccount account = mainUser.getBankAccounts().get(i);
            accountNames[i] = account.getAccountno() + " - Balance: " + account.getCash();
        }

        new AlertDialog.Builder(getContext())
                .setTitle("Select Bank Account to Pay")
                .setItems(accountNames, (dialog, which) -> {
                    BankAccount selectedAccount = mainUser.getBankAccounts().get(which);
                    if (selectedAccount.getCash() >= bill.getAmount()) {
                        // Trừ tiền và cập nhật tài khoản
                        selectedAccount.setCash(selectedAccount.getCash() - bill.getAmount());
                        updateBankAccount(selectedAccount);

                        // Xóa bill khỏi database bất đồng bộ, dùng callback
                        removeBillFromDatabase(bill, success -> {
                            if (success) {
                                // Xóa bill khỏi danh sách và cập nhật UI
                                billList.remove(position);
                                billAdapter.notifyItemRemoved(position);
                                billAdapter.notifyItemRangeChanged(position, billList.size());

                                // Thêm lịch sử giao dịch
                                History hs = new History(mainUser.getId(), "Bill Paid (" + bill.getType() + ")", getDateRealTime());
                                mainUser.getHistory().push(hs);
                                historyToDatabase(hs);

                                Toast.makeText(getContext(), "Bill Paid", Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(getContext(), "Failed to delete bill from database", Toast.LENGTH_LONG).show();
                            }
                        });

                    } else {
                        Toast.makeText(getContext(), "Not enough money in selected account", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }




    private void showConfirmPayDialog(Bill bill, int position) {
        new AlertDialog.Builder(getContext())
                .setTitle("Pay Bill")
                .setMessage("Do you want to pay " + bill.getType() + " bill of amount " + bill.getAmount() + " TL?")
                .setPositiveButton("Pay", (dialog, which) -> {
                    // Thay vì tự chọn account, show dialog chọn account
                    showChooseAccountDialog(bill, position);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }


    private void payBill(Bill bill, int position) {
        if (mainUser == null || mainUser.getBankAccounts() == null || mainUser.getBankAccounts().isEmpty()) {
            Toast.makeText(getContext(), "No bank accounts available", Toast.LENGTH_LONG).show();
            return;
        }

        int max = Integer.MIN_VALUE;
        int index = -1;

        for (int i = 0; i < mainUser.getBankAccounts().size(); i++) {
            if (mainUser.getBankAccounts().get(i).getCash() > max) {
                max = mainUser.getBankAccounts().get(i).getCash();
                index = i;
            }
        }

        if (index == -1) {
            Toast.makeText(getContext(), "No bank accounts available", Toast.LENGTH_LONG).show();
            return;
        }

        BankAccount chosenAccount = mainUser.getBankAccounts().get(index);

        if (bill.getAmount() <= chosenAccount.getCash()) {
            // Trừ tiền
            chosenAccount.setCash(chosenAccount.getCash() - bill.getAmount());
            updateBankAccount(chosenAccount);

            // Xóa hóa đơn khỏi CSDL bất đồng bộ, dùng callback
            removeBillFromDatabase(bill, success -> {
                if (success) {
                    // Xóa bill khỏi danh sách và cập nhật adapter UI
                    billList.remove(position);
                    billAdapter.notifyItemRemoved(position);
                    billAdapter.notifyItemRangeChanged(position, billList.size());

                    // Thêm lịch sử
                    History hs = new History(mainUser.getId(), "Bill Paid (" + bill.getType() + ")", getDateRealTime());
                    mainUser.getHistory().push(hs);
                    historyToDatabase(hs);

                    Toast.makeText(getContext(), "Bill Paid", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(getContext(), "Failed to delete bill from database", Toast.LENGTH_LONG).show();
                }
            });

        } else {
            Toast.makeText(getContext(), "You don't have enough money", Toast.LENGTH_LONG).show();
        }
    }
    public interface SimpleCallback {
        void onComplete(boolean success);
    }


    private void updateBankAccount(BankAccount bankac) {
        ParseQuery<ParseObject> queryBankAccount = ParseQuery.getQuery("BankAccount");
        queryBankAccount.whereEqualTo("accountNo", bankac.getAccountno());
        queryBankAccount.findInBackground((objects, e) -> {
            if (e != null) {
                e.printStackTrace();
            } else {
                if (objects.size() > 0) {
                    ParseObject object = objects.get(0);
                    object.put("cash", bankac.getCash());
                    object.saveInBackground(saveException -> {
                        if (saveException != null) {
                            Toast.makeText(getContext(), saveException.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                } else {
                    // Nếu không có, tạo mới
                    accountsToDatabase(bankac);
                }
            }
        });
    }


    private void accountsToDatabase(BankAccount bankAc) {
        ParseObject object = new ParseObject("BankAccount");
        object.put("accountNo", bankAc.getAccountno());
        object.put("userId", mainUser.getId());
        object.put("cash", bankAc.getCash());
        object.saveInBackground(e -> {
            if (e != null) {
                Toast.makeText(getApplicationContext(), e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private interface DeleteCallback {
        void onComplete(boolean success);
    }

    private void removeBillFromDatabase(Bill bill, SimpleCallback callback) {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Bill");
        query.whereEqualTo("userId", mainUser.getId());
        query.whereEqualTo("type", bill.getType());
        query.whereEqualTo("amount", bill.getAmount());

        Date date = bill.getDate();

        Calendar calStart = Calendar.getInstance();
        calStart.setTime(date);
        calStart.set(Calendar.HOUR_OF_DAY, 0);
        calStart.set(Calendar.MINUTE, 0);
        calStart.set(Calendar.SECOND, 0);
        calStart.set(Calendar.MILLISECOND, 0);

        Calendar calEnd = Calendar.getInstance();
        calEnd.setTime(date);
        calEnd.set(Calendar.HOUR_OF_DAY, 23);
        calEnd.set(Calendar.MINUTE, 59);
        calEnd.set(Calendar.SECOND, 59);
        calEnd.set(Calendar.MILLISECOND, 999);

        query.whereGreaterThanOrEqualTo("date", calStart.getTime());
        query.whereLessThanOrEqualTo("date", calEnd.getTime());

        query.findInBackground((objects, e) -> {
            if (e == null) {
                if (objects.size() > 0) {
                    int[] deletedCount = {0};
                    int total = objects.size();

                    for (ParseObject obj : objects) {
                        obj.deleteInBackground(deleteException -> {
                            if (deleteException != null) {
                                callback.onComplete(false);
                            } else {
                                deletedCount[0]++;
                                if (deletedCount[0] == total) {
                                    callback.onComplete(true);
                                }
                            }
                        });
                    }
                } else {
                    callback.onComplete(false); // Không tìm thấy bill để xóa
                }
            } else {
                e.printStackTrace();
                callback.onComplete(false);
            }
        });
    }







    private void historyToDatabase(History history) {
        ParseObject object = new ParseObject("History");
        object.put("process", history.getProcess());
        object.put("userId", mainUser.getId());
        object.put("date", history.getDateDate());
        object.saveInBackground(e -> {
            // No special action on success or failure here
        });
    }

    private Date getDateRealTime() {
        return Calendar.getInstance().getTime();
    }
}
