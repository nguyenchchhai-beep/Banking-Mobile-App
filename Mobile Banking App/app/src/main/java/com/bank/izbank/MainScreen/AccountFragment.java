package com.bank.izbank.MainScreen;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.Adapters.HistoryAdapter;
import com.bank.izbank.Adapters.MyBankAccountAdapter;
import com.bank.izbank.Adapters.MyCreditCardAdapter;
import com.bank.izbank.R;
import com.bank.izbank.UserInfo.BankAccount;
import com.bank.izbank.UserInfo.CreditCard;
import com.bank.izbank.Sign.SignIn;
import com.bank.izbank.UserInfo.History;
import com.parse.FindCallback;
import com.parse.FunctionCallback;
import com.parse.ParseCloud;
import com.parse.ParseException;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.ParseUser;
import com.parse.SaveCallback;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Stack;

import static com.bank.izbank.Sign.SignIn.mainUser;
import static com.parse.Parse.getApplicationContext;

public class AccountFragment extends Fragment {
    LinearLayout linear_layout_request_money,linear_layout_send_money, linear_layout_history;
    ImageView add_bank_account, add_credit_card;
    RecyclerView recyclerView;
    RecyclerView recyclerViewbankaccount, recyclerViewHistory;
    TextView text_view_name, date,text_view_total_money;
    ArrayList<CreditCard> myCreditCard;
    ArrayList<BankAccount> myBankAccount;
    BankAccount sendUser = null;
    String bankAccountAnother = null;
    String anotherUserid;
    private HistoryAdapter historyAdapter;
    ImageView imgRecharge;
    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_1, container, false);

        imgRecharge = view.findViewById(R.id.img_recharge);

        imgRecharge.setOnClickListener(v -> showRechargeDialog());

        return view;
    }
    private void showRechargeDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View dialogView = inflater.inflate(R.layout.dialog_recharge, null);
        builder.setView(dialogView);

        EditText edtPhone = dialogView.findViewById(R.id.edt_dialog_phone);
        EditText edtAmount = dialogView.findViewById(R.id.edt_dialog_amount);
        Spinner spinnerAccounts = dialogView.findViewById(R.id.spinner_dialog_accounts);

        List<BankAccount> accounts = mainUser.getBankAccounts();
        List<String> labels = new ArrayList<>();
        for (BankAccount acc : accounts) {
            labels.add(acc.getAccountno() + " - Balance: " + acc.getCash());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAccounts.setAdapter(adapter);

        builder.setTitle("Nạp tiền điện thoại");
        builder.setPositiveButton("Nạp", (dialog, which) -> {
            String phone = edtPhone.getText().toString().trim();
            String amountStr = edtAmount.getText().toString().trim();

            if (phone.isEmpty() || amountStr.isEmpty()) {
                Toast.makeText(getContext(), "Vui lòng điền đủ thông tin", Toast.LENGTH_SHORT).show();
                return;
            }

            int amount;
            try {
                amount = Integer.parseInt(amountStr);
                if (amount <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                Toast.makeText(getContext(), "Số tiền không hợp lệ", Toast.LENGTH_SHORT).show();
                return;
            }

            int index = spinnerAccounts.getSelectedItemPosition();
            BankAccount selected = accounts.get(index);

            if (selected.getCash() < amount) {
                Toast.makeText(getContext(), "Không đủ tiền", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> params = new HashMap<>();
            params.put("userId", ParseUser.getCurrentUser().getObjectId());

            ParseCloud.callFunctionInBackground("sendOtp", params, (result, e) -> {
                if (e == null) {
                    // Hiển thị dialog nhập OTP
                    EditText otpInput = new EditText(getContext());
                    otpInput.setHint("Nhập mã OTP");
                    otpInput.setInputType(InputType.TYPE_CLASS_NUMBER);

                    new AlertDialog.Builder(getContext())
                            .setTitle("Xác thực OTP")
                            .setView(otpInput)
                            .setPositiveButton("Xác nhận", (d, w) -> {
                                String enteredOtp = otpInput.getText().toString();

                                Map<String, Object> verifyParams = new HashMap<>();
                                verifyParams.put("userId", ParseUser.getCurrentUser().getObjectId());
                                verifyParams.put("otp", enteredOtp);

                                ParseCloud.callFunctionInBackground("verifyOtp", verifyParams, (verifyResult, ex) -> {
                                    if (ex == null) {
                                        // Trừ tiền, lưu lịch sử sau khi xác thực OTP thành công
                                        selected.setCash(selected.getCash() - amount);
                                        updateBankAccount(selected);

                                        History hs = new History(mainUser.getId(),
                                                "Nạp tiền điện thoại: " + phone + " - " + amount + "đ",
                                                getDateRealTime());
                                        mainUser.getHistory().push(hs);
                                        historyToDatabase(hs);

                                        Toast.makeText(getContext(), "Nạp thành công!", Toast.LENGTH_LONG).show();
                                    } else {
                                        Toast.makeText(getContext(), "OTP không hợp lệ", Toast.LENGTH_LONG).show();
                                    }
                                });
                            })
                            .setNegativeButton("Huỷ", null)
                            .show();
                } else {
                    Toast.makeText(getContext(), "Gửi OTP thất bại: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });

        });

        builder.setNegativeButton("Hủy", null);
        builder.show();
    }
    private Date getDateRealTime() {
        return new Date(); // Trả về thời điểm hiện tại
    }




    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ImageView imgFindBank = view.findViewById(R.id.img_find_bank);
        imgFindBank.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), OsmMapActivity.class);
            startActivity(intent);
        });
        myCreditCard = mainUser.getCreditcards();
        myBankAccount = mainUser.getBankAccounts();

        define();
        setDate();
        click();
        setTotalMoney(myBankAccount);

        text_view_name.setText("HELLO, " + mainUser.getName().toUpperCase()+".");


        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));

        recyclerViewbankaccount.setHasFixedSize(true);
        recyclerViewbankaccount.setLayoutManager(new LinearLayoutManager(getActivity()));

        MyCreditCardAdapter myCreditCardAdapter = new MyCreditCardAdapter(myCreditCard,getActivity(),myBankAccount ,recyclerViewbankaccount);
        recyclerView.setAdapter(myCreditCardAdapter);

        MyBankAccountAdapter myBankAccountAdapter = new MyBankAccountAdapter(myBankAccount,getActivity() );
        recyclerViewbankaccount.setAdapter(myBankAccountAdapter);

    }

    public void define(){


        text_view_name = getView().findViewById(R.id.text_view_name);
        date = getView().findViewById(R.id.text_view_date_main);
        recyclerView = getView().findViewById(R.id.recyclerview_credit_card);
        recyclerViewbankaccount = getView().findViewById(R.id.recyclerview_bank_account);
        add_bank_account = getView().findViewById(R.id.image_view_add_bank_account);
        add_credit_card = getView().findViewById(R.id.image_view_add_credit_card);
        linear_layout_request_money = getView().findViewById(R.id.linear_layout_request_money);
        text_view_total_money = getView().findViewById(R.id.text_view_total_money);
        linear_layout_send_money = getView().findViewById(R.id.linear_layout_send_money);
        linear_layout_history = getView().findViewById(R.id.linear_layout_history);

    }


    public void setTotalMoney(ArrayList<BankAccount> MyBankAccounts){
        int totalmoney = 0;
        for (int i = 0; i<MyBankAccounts.size();i++){
            totalmoney += MyBankAccounts.get(i).getCash();
        }
        text_view_total_money.setText(Integer.toString(totalmoney));
    }
    public void accountsToDatabase(BankAccount bankAc){
        ParseObject object=new ParseObject("BankAccount");
        object.put("accountNo",bankAc.getAccountno());
        object.put("userId", mainUser.getId());

        object.put("cash", bankAc.getCash());


        object.saveInBackground(new SaveCallback() {
            @Override
            public void done(ParseException e) {
                if(e != null){
                    Toast.makeText(getApplicationContext(),e.getLocalizedMessage().toString(),Toast.LENGTH_LONG).show();
                }
                else{


                }
            }
        });
    }

    public void cardsToDatabase(CreditCard card){
        ParseObject object=new ParseObject("CreditCard");
        object.put("creditCardNo",card.getCreditCardNo());
        object.put("userId", mainUser.getId());

        object.put("limit",String.valueOf(card.getLimit()));


        object.saveInBackground(new SaveCallback() {
            @Override
            public void done(ParseException e) {
                if(e != null){
                    Toast.makeText(getApplicationContext(),e.getLocalizedMessage().toString(),Toast.LENGTH_LONG).show();
                }
                else{


                }
            }
        });
    }
    public void historyToDatabase(History history){
        ParseObject object=new ParseObject("History");
        object.put("process",history.getProcess());
        object.put("userId", mainUser.getId());

        object.put("date",history.getDateDate());


        object.saveInBackground(new SaveCallback() {
            @Override
            public void done(ParseException e) {
                if(e != null){
                    Toast.makeText(getApplicationContext(),e.getLocalizedMessage().toString(),Toast.LENGTH_LONG).show();
                }
                else{


                }
            }
        });
    }

    public void updateBankAccount(BankAccount bankac){
        ParseQuery<ParseObject> queryBankAccount=ParseQuery.getQuery("BankAccount");
        queryBankAccount.whereEqualTo("accountNo", bankac.getAccountno());
        queryBankAccount.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if(e!=null){
                    e.printStackTrace();
                }else{

                    if(objects.size()>0){
                        for(ParseObject object:objects){
                            object.deleteInBackground();

                            accountsToDatabase(bankac);
                        }
                    }
                }
            }
        });
    }
    public void updateBankAccountAnotherUser(BankAccount bankac, String userId){
        ParseQuery<ParseObject> queryBankAccount=ParseQuery.getQuery("BankAccount");
        queryBankAccount.whereEqualTo("accountNo", bankac.getAccountno());
        queryBankAccount.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if(e!=null){
                    e.printStackTrace();
                }else{

                    if(objects.size()>0){
                        for(ParseObject object:objects){
                            object.deleteInBackground();

                            accountsToDatabaseAnotherUser(bankac,userId);
                        }
                    }
                }
            }
        });
    }
    public void accountsToDatabaseAnotherUser(BankAccount bankAc,String userId){
        ParseObject object=new ParseObject("BankAccount");
        object.put("accountNo",bankAc.getAccountno());
        object.put("userId", userId);

        object.put("cash", bankAc.getCash());


        object.saveInBackground(new SaveCallback() {
            @Override
            public void done(ParseException e) {
                if(e != null){
                    Toast.makeText(getApplicationContext(),e.getLocalizedMessage().toString(),Toast.LENGTH_LONG).show();
                }
                else{


                }
            }
        });
    }
    private void sendRequestAddBankAccount(int amount) {
        ParseObject request = new ParseObject("Request");
        request.put("userId", mainUser.getId());       // id user
        request.put("username", mainUser.getId()); // hoặc tùy bạn lưu tên user như nào
        request.put("amount", amount);
        request.put("accountNo", generateAccountNo());  // bạn tạo hàm generate số tài khoản mới
        request.put("status", "pending");
        request.saveInBackground(e -> {
            if (e == null) {
                Toast.makeText(getContext(), "Request sent, please wait for staff approval.", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(getContext(), "Failed to send request: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
    private String generateAccountNo() {
        // Ví dụ sinh số tài khoản ngẫu nhiên 10 chữ số
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }


    public void click(){
        linear_layout_history.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlertDialog.Builder history_popup=new AlertDialog.Builder(getContext());

                history_popup.setTitle("HISTORY");

                history_popup.setView(R.layout.history_popup);
                LayoutInflater inflater = getActivity().getLayoutInflater();
                View dialogView= inflater.inflate(R.layout.history_popup, null);
                history_popup.setView(dialogView);
                recyclerViewHistory =(RecyclerView)dialogView.findViewById(R.id.history_recycler_view);
                recyclerViewHistory.setLayoutManager(new LinearLayoutManager(getActivity()));

                historyAdapter=new HistoryAdapter(stackToArrayList(mainUser.getHistory()),getActivity(),getContext());
                recyclerViewHistory.setAdapter(historyAdapter);
                historyAdapter.notifyDataSetChanged();
                history_popup.create().show();
            }
        });
        add_bank_account.setOnClickListener(v -> {
            if (myBankAccount.size() >= 5) {
                Toast.makeText(getContext(), "YOU CAN'T ADD MORE THAN 5 BANK ACCOUNT", Toast.LENGTH_LONG).show();
            } else {
                final EditText editText = new EditText(getContext());
                editText.setHint("0");
                editText.setInputType(InputType.TYPE_CLASS_NUMBER);
                AlertDialog.Builder ad = new AlertDialog.Builder(getContext());
                ad.setTitle("How Much Money Do You Want?");
                ad.setIcon(R.drawable.icon_save_money);
                ad.setView(editText);
                ad.setNegativeButton("SEND REQUEST", (dialog, which) -> {
                    try {
                        int amount = Integer.parseInt(editText.getText().toString());
                        sendRequestAddBankAccount(amount);
                    } catch (NumberFormatException e) {
                        sendRequestAddBankAccount(0);
                    }
                });
                ad.create().show();
            }
        });
        add_credit_card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (myCreditCard.size()>=5){
                    Toast.makeText(getContext(), "YOU CANT ADD MORE THAN 5 CREDIT CARD", Toast.LENGTH_LONG).show();
                }
                else{


                    final EditText editText = new EditText(getContext());
                    editText.setHint("0");
                    editText.setInputType(InputType.TYPE_CLASS_NUMBER);
                    AlertDialog.Builder ad = new AlertDialog.Builder(getContext());
                    ad.setTitle("How Much Credit Card Limit Do You Want?");
                    ad.setIcon(R.drawable.icon_credit_card);
                    ad.setView(editText);
                    ad.setNegativeButton("ADD", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int i) {
                            try {
                                myCreditCard.add(new CreditCard(Integer.parseInt(editText.getText().toString())));
                                MyCreditCardAdapter myCreditCardAdapter = new MyCreditCardAdapter(myCreditCard,getActivity(),myBankAccount ,recyclerViewbankaccount);
                                recyclerView.setAdapter(myCreditCardAdapter);


                            }catch (NumberFormatException e){
                                myCreditCard.add(new CreditCard(0));
                                MyCreditCardAdapter myCreditCardAdapter = new MyCreditCardAdapter(myCreditCard,getActivity(),myBankAccount ,recyclerViewbankaccount);
                                recyclerView.setAdapter(myCreditCardAdapter);

                            }
                            cardsToDatabase(myCreditCard.get(myCreditCard.size()-1));
                            History hs = new History(mainUser.getId(),"New Credit Card Added.",getDate() );
                            mainUser.getHistory().push(hs);
                            historyToDatabase(hs);

                        }
                    });
                    ad.create().show();

                }


            }
        });
        linear_layout_request_money.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (myBankAccount.size() == 0) {
                    AlertDialog.Builder ad = new AlertDialog.Builder(getContext());
                    ad.setTitle("You don't have any bank account. Please add one before request.");
                    ad.setNegativeButton("CLOSE", (dialogInterface, i) -> {});
                    ad.create().show();
                } else {
                    final EditText editText = new EditText(getContext());
                    editText.setHint("How Much Do You Want to Request?");
                    editText.setInputType(InputType.TYPE_CLASS_NUMBER);

                    AlertDialog.Builder ad = new AlertDialog.Builder(getContext());
                    ad.setTitle("Which Bank Account Do You Want to Request?");
                    ad.setIcon(R.drawable.icon_credit_card);
                    ad.setView(editText);

                    String[] items = new String[myBankAccount.size()];
                    for (int i = 0; i < myBankAccount.size(); i++) {
                        String data = myBankAccount.get(i).getAccountno() + "  $" + myBankAccount.get(i).getCash();
                        items[i] = data;
                    }

                    final int[] checkedItem = {0};
                    ad.setSingleChoiceItems(items, checkedItem[0], (dialogInterface, i) -> checkedItem[0] = i);

                    ad.setNegativeButton("Request", (dialogInterface, i) -> {
                        int selectedIndex = checkedItem[0];
                        BankAccount selectedAccount = myBankAccount.get(selectedIndex);
                        String accountNo = selectedAccount.getAccountno();

                        int amount;
                        try {
                            amount = Integer.parseInt(editText.getText().toString());
                            if (amount <= 0) {
                                Toast.makeText(getContext(), "Amount must be greater than 0", Toast.LENGTH_SHORT).show();
                                return;
                            }
                        } catch (NumberFormatException e) {
                            Toast.makeText(getContext(), "Invalid amount", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        // Gửi yêu cầu lên Parse (class: Request)
                        ParseObject request = new ParseObject("Request");
                        request.put("username", mainUser.getId());
                        request.put("accountNo", accountNo);
                        request.put("amount", amount);
                        request.put("status", "pending"); // chờ nhân viên duyệt

                        request.saveInBackground(e -> {
                            if (e == null) {
                                Toast.makeText(getContext(), "Request sent successfully! Please wait for approval.", Toast.LENGTH_LONG).show();

                                History hs = new History(mainUser.getId(), "Requested $" + amount + " to account " + accountNo, getDate());
                                mainUser.getHistory().push(hs);
                                historyToDatabase(hs);
                            } else {
                                Toast.makeText(getContext(), "Failed to send request: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
                    });

                    ad.create().show();
                }
            }
        });


        linear_layout_send_money.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlertDialog.Builder ad = new AlertDialog.Builder(getContext());
                ad.setTitle("What Do You Want to Do?");
                ad.setIcon(R.drawable.icon_save_money);
                String arr[] = {("SEND MONEY TO ONE OF YOUR ACCOUNTS") , "SEND ANOTHER PERSON"};
                ad.setItems(arr, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0:
                                AlertDialog.Builder ad2 = new AlertDialog.Builder(getContext());

                                ad2.setTitle("Which Bank Account Do You Want to Send From?");
                                ad2.setIcon(R.drawable.icon_save_money);

                                String[] items = new String[myBankAccount.size()];
                                for (int i =0; i<myBankAccount.size();i++){
                                    String data= myBankAccount.get(i).getAccountno() + "  $" + Integer.toString(myBankAccount.get(i).getCash());
                                    items[i] = data;
                                }
                                final int[] from = {0};
                                ad2.setSingleChoiceItems(items, from[0], new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialogInterface, int i) {
                                        from[0] =i;
                                    }
                                });
                                ad2.setNegativeButton("CONTINUE", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        AlertDialog.Builder ad3 = new AlertDialog.Builder(getContext());

                                        ad3.setTitle("Which Bank Account Do You Want to Send to?");
                                        ad3.setIcon(R.drawable.icon_save_money);

                                        String[] items = new String[myBankAccount.size()];
                                        for (int i =0; i<myBankAccount.size();i++){
                                            String data= myBankAccount.get(i).getAccountno() + "  $" + Integer.toString(myBankAccount.get(i).getCash());
                                            items[i] = data;
                                        }
                                        final int[] to = {0};
                                        ad3.setSingleChoiceItems(items, to[0], new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface dialogInterface, int i) {
                                                to[0] =i;
                                            }
                                        });
                                        ad3.setNegativeButton("CONTINUE", new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface dialog, int which) {
                                                final EditText editText = new EditText(getContext());
                                                editText.setHint("0");
                                                editText.setInputType(InputType.TYPE_CLASS_NUMBER);

                                                AlertDialog.Builder ad4 = new AlertDialog.Builder(getContext());

                                                ad4.setTitle("How Much Do You Want To Send?");
                                                ad4.setIcon(R.drawable.icon_credit_card);
                                                ad4.setView(editText);
                                                ad4.setNegativeButton("CONTINUE", new DialogInterface.OnClickListener() {
                                                    @Override
                                                    public void onClick(DialogInterface dialog, int which) {
                                                        try {
                                                            int toint = to[0];
                                                            int fromint = from[0];
                                                            if (Integer.parseInt(editText.getText().toString())<= myBankAccount.get(fromint).getCash()){
                                                                myBankAccount.get(toint).setCash(myBankAccount.get(toint).getCash()+Integer.parseInt(editText.getText().toString()));
                                                                myBankAccount.get(fromint).setCash(myBankAccount.get(fromint).getCash() - Integer.parseInt(editText.getText().toString()));
                                                                MyBankAccountAdapter myBankAccountAdapter = new MyBankAccountAdapter(myBankAccount,getActivity() );
                                                                recyclerViewbankaccount.setAdapter(myBankAccountAdapter);
                                                                updateBankAccount(myBankAccount.get(fromint));
                                                                updateBankAccount(myBankAccount.get(toint));
                                                                History hs = new History(mainUser.getId(),"Money Sent to Your Account.",getDate() );
                                                                mainUser.getHistory().push(hs);
                                                                historyToDatabase(hs);

                                                            }
                                                            else{
                                                                Toast.makeText(getApplicationContext(),"You don't have enough money.",Toast.LENGTH_LONG).show();
                                                            }
                                                        }catch (NumberFormatException e){

                                                        }

                                                    }
                                                });
                                                ad4.create().show();

                                            }
                                        });
                                        ad3.create().show();
                                    }
                                });
                                ad2.create().show();
                                break;

                            case 1:

                                final EditText editText = new EditText(getContext());
                                editText.setHint("Bank Account No");
                                editText.setInputType(InputType.TYPE_CLASS_NUMBER);

                                AlertDialog.Builder typeAccountNo = new AlertDialog.Builder(getContext());

                                typeAccountNo.setTitle("Type Account No Which you want to send.");
                                typeAccountNo.setIcon(R.drawable.icon_save_money);
                                typeAccountNo.setView(editText);
                                typeAccountNo.setNegativeButton("CONTINUE", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        ParseQuery<ParseObject>  query=ParseQuery.getQuery("BankAccount");
                                        query.whereEqualTo("accountNo",editText.getText().toString());
                                        bankAccountAnother = editText.getText().toString();
                                        query.findInBackground(new FindCallback<ParseObject>() {
                                            @Override
                                            public void done(List<ParseObject> objects, ParseException e) {
                                                if(e!=null){
                                                    e.printStackTrace();
                                                }else{
                                                    if(objects.size()>0){
                                                        for(ParseObject object:objects){

                                                            anotherUserid = object.getString("userId");
                                                            String bankno=object.getString("accountNo");
                                                            String cash = object.getString("cash");
                                                            int cashValue = 0;
                                                            if (cash != null && !cash.isEmpty()) {
                                                                try {
                                                                    cashValue = Integer.parseInt(cash);
                                                                } catch (NumberFormatException ex) {
                                                                    cashValue = 0;  // Hoặc xử lý khác nếu muốn
                                                                }
                                                            }
                                                            sendUser = new BankAccount(bankno, cashValue);


                                                            break;

                                                        }



                                                    }
                                                    else {
                                                        Toast.makeText(getApplicationContext(),"Invalid Bank No",Toast.LENGTH_LONG).show();
                                                    }
                                                }

                                            }
                                        });

                                        AlertDialog.Builder adFrom = new AlertDialog.Builder(getContext());

                                        adFrom.setTitle("Which Bank Account Do You Want to Send From?");
                                        adFrom.setIcon(R.drawable.icon_save_money);

                                        String[] items = new String[myBankAccount.size()];
                                        for (int i =0; i<myBankAccount.size();i++){
                                            String data= myBankAccount.get(i).getAccountno() + "  $" + Integer.toString(myBankAccount.get(i).getCash());
                                            items[i] = data;
                                        }
                                        final int[] from = {0};
                                        adFrom.setSingleChoiceItems(items, from[0], new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface dialogInterface, int i) {
                                                from[0] =i;
                                            }
                                        });
                                        adFrom.setNegativeButton("CONTINUE", new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface dialog, int which) {
                                                final EditText editText = new EditText(getContext());
                                                editText.setHint("0");
                                                editText.setInputType(InputType.TYPE_CLASS_NUMBER);

                                                AlertDialog.Builder adTypeMoney = new AlertDialog.Builder(getContext());
                                                adTypeMoney.setTitle("How Much Do You Want To Send?");
                                                adTypeMoney.setIcon(R.drawable.icon_credit_card);
                                                adTypeMoney.setView(editText);
                                                adTypeMoney.setNegativeButton("CONTINUE", new DialogInterface.OnClickListener() {
                                                    @Override
                                                    public void onClick(DialogInterface dialog, int which) {
                                                        if (sendUser == null) {
                                                            Toast.makeText(getContext(), "Invalid user", Toast.LENGTH_LONG).show();
                                                            return;
                                                        }

                                                        String amountStr = editText.getText().toString();
                                                        if (amountStr.isEmpty()) {
                                                            Toast.makeText(getContext(), "Please enter amount", Toast.LENGTH_LONG).show();
                                                            return;
                                                        }

                                                        int amount = Integer.parseInt(amountStr);
                                                        if (myBankAccount.get(from[0]).getCash() < amount) {
                                                            Toast.makeText(getContext(), "You don't have enough money.", Toast.LENGTH_LONG).show();
                                                            return;
                                                        }

                                                        // Step 1: Gửi OTP
                                                        Map<String, Object> params = new HashMap<>();
                                                        params.put("userId", ParseUser.getCurrentUser().getObjectId()); // ✅ Dùng ParseUser đúng

                                                        ParseCloud.callFunctionInBackground("sendOtp", params, new FunctionCallback<String>() {
                                                            @Override
                                                            public void done(String result, ParseException e) {
                                                                if (e == null) {
                                                                    // ✅ Hiển thị hộp thoại nhập OTP
                                                                    EditText otpInput = new EditText(getContext());
                                                                    otpInput.setHint("Enter OTP");
                                                                    otpInput.setInputType(InputType.TYPE_CLASS_NUMBER);

                                                                    AlertDialog.Builder otpDialog = new AlertDialog.Builder(getContext());
                                                                    otpDialog.setTitle("OTP Verification");
                                                                    otpDialog.setView(otpInput);
                                                                    otpDialog.setPositiveButton("Verify", new DialogInterface.OnClickListener() {
                                                                        @Override
                                                                        public void onClick(DialogInterface dialog, int which) {
                                                                            String enteredOtp = otpInput.getText().toString();
                                                                            if (enteredOtp.isEmpty()) {
                                                                                Toast.makeText(getContext(), "Please enter OTP", Toast.LENGTH_LONG).show();
                                                                                return;
                                                                            }

                                                                            // ✅ Gọi verifyOtp với userId đúng
                                                                            Map<String, Object> verifyParams = new HashMap<>();
                                                                            verifyParams.put("userId", ParseUser.getCurrentUser().getObjectId()); // ✅ Chính xác
                                                                            verifyParams.put("otp", enteredOtp);

                                                                            ParseCloud.callFunctionInBackground("verifyOtp", verifyParams, new FunctionCallback<String>() {
                                                                                @Override
                                                                                public void done(String res, ParseException e) {
                                                                                    if (e == null) {
                                                                                        // ✅ Xác minh thành công → chuyển tiền
                                                                                        sendUser.setCash(sendUser.getCash() + amount);
                                                                                        myBankAccount.get(from[0]).setCash(myBankAccount.get(from[0]).getCash() - amount);

                                                                                        updateBankAccountAnotherUser(sendUser, anotherUserid);
                                                                                        updateBankAccount(myBankAccount.get(from[0]));

                                                                                        MyBankAccountAdapter myBankAccountAdapter = new MyBankAccountAdapter(myBankAccount, getActivity());
                                                                                        recyclerViewbankaccount.setAdapter(myBankAccountAdapter);

                                                                                        History hs = new History(ParseUser.getCurrentUser().getObjectId(), "Money Sent to Another User.", getDate()); // ✅ Dùng objectId từ ParseUser
                                                                                        historyToDatabase(hs);

                                                                                        Toast.makeText(getContext(), "Transfer completed.", Toast.LENGTH_LONG).show();
                                                                                    } else {
                                                                                        Toast.makeText(getContext(), "OTP verification failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                                                                    }
                                                                                }
                                                                            });
                                                                        }
                                                                    });
                                                                    otpDialog.setNegativeButton("Cancel", null);
                                                                    otpDialog.show();
                                                                } else {
                                                                    Toast.makeText(getContext(), "Failed to send OTP: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                                                    Log.d("DEBUG", "UserID to send OTP: " + ParseUser.getCurrentUser().getObjectId()); // ✅ In đúng objectId
                                                                }
                                                            }
                                                        });

                                                    }
                                                });

                                                adTypeMoney.show();
                                            }

                                        });
                                        adFrom.create().show();

                                    }
                                });
                                typeAccountNo.create().show();


                        }
                    }
                });
                ad.create().show();
            }
        });


    }

    public ArrayList<History> stackToArrayList(Stack<History> stack){
         ArrayList<History> arraylistHistory = new ArrayList<>();
         while (stack.size() !=0){
             arraylistHistory.add(stack.pop());
         }
         for (int i =arraylistHistory.size()-1;i>=0; i-- ) {
             mainUser.getHistory().push(arraylistHistory.get(i));
        }
         return arraylistHistory;
    }

    public void setDate(){
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy");
        Date currentTime = Calendar.getInstance().getTime();
        date.setText(format.format(currentTime));

    }
    public Date getDate(){
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy");
        Date currentTime = Calendar.getInstance().getTime();
        return currentTime;
    }



}
