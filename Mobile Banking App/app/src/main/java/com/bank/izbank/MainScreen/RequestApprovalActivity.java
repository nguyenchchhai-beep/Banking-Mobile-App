package com.bank.izbank.MainScreen;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.R;
import com.parse.FindCallback;
import com.parse.ParseException;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.SaveCallback;

import java.util.ArrayList;
import java.util.List;

public class RequestApprovalActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    List<ParseObject> requests = new ArrayList<>();
    RequestAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_approval);

        recyclerView = findViewById(R.id.recyclerview_requests);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new RequestAdapter(requests);
        recyclerView.setAdapter(adapter);

        loadRequests();
    }

    private void loadRequests() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Request");

        query.whereEqualTo("status", "pending"); // Chỉ lấy các request chưa duyệt
        query.findInBackground((objects, e) -> {
            if (e == null) {
                requests.clear();
                requests.addAll(objects);
                adapter.notifyDataSetChanged();
            } else {
                Toast.makeText(this, "Error loading requests: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.RequestViewHolder> {

        List<ParseObject> data;

        RequestAdapter(List<ParseObject> data) {
            this.data = data;
        }

        @NonNull
        @Override
        public RequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_request, parent, false);
            return new RequestViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RequestViewHolder holder, int position) {
            ParseObject request = data.get(position);
            String username = request.getString("username");  // Lấy đúng key username
            String accountNo = request.getString("accountNo");
            int amount = request.getInt("amount");
            String info = "User: " + username + "\nAccount: " + accountNo + "\nAmount: $" + amount;
            holder.textRequestInfo.setText(info);

            holder.btnApprove.setOnClickListener(v -> approveRequest(request, position));
            holder.btnReject.setOnClickListener(v -> rejectRequest(request, position));
        }


        @Override
        public int getItemCount() {
            return data.size();
        }

        class RequestViewHolder extends RecyclerView.ViewHolder {
            TextView textRequestInfo;
            Button btnApprove, btnReject;

            public RequestViewHolder(@NonNull View itemView) {
                super(itemView);
                textRequestInfo = itemView.findViewById(R.id.text_request_info);
                btnApprove = itemView.findViewById(R.id.btn_approve);
                btnReject = itemView.findViewById(R.id.btn_reject);
            }
        }
    }

    private void approveRequest(ParseObject request, int position) {
        String userId = request.getString("userId");
        String accountNo = request.getString("accountNo");
        int amount = request.getInt("amount");

        ParseQuery<ParseObject> query = ParseQuery.getQuery("BankAccount");
        query.whereEqualTo("accountNo", accountNo);
        query.findInBackground((accounts, e) -> {
            if (e == null) {
                if (accounts.size() > 0) {
                    // Cập nhật tài khoản có sẵn
                    ParseObject bankAccount = accounts.get(0);
                    int currentCash = bankAccount.getInt("cash");
                    bankAccount.put("cash", currentCash + amount);
                    bankAccount.saveInBackground(saveErr -> {
                        if (saveErr == null) {
                            updateRequestStatus(request, position);
                        } else {
                            Toast.makeText(this, "Error updating bank account: " + saveErr.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    // Tạo mới tài khoản BankAccount
                    ParseObject bankAccount = new ParseObject("BankAccount");
                    bankAccount.put("userId", userId);
                    bankAccount.put("accountNo", accountNo);
                    bankAccount.put("cash", amount);
                    bankAccount.saveInBackground(saveErr -> {
                        if (saveErr == null) {
                            updateRequestStatus(request, position);
                        } else {
                            Toast.makeText(this, "Error creating bank account: " + saveErr.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } else {
                Toast.makeText(this, "Error finding bank account: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateRequestStatus(ParseObject request, int position) {
        request.put("status", "approved");
        request.saveInBackground(saveReqErr -> {
            if (saveReqErr == null) {
                Toast.makeText(this, "Request approved!", Toast.LENGTH_SHORT).show();
                requests.remove(position);
                adapter.notifyItemRemoved(position);
            } else {
                Toast.makeText(this, "Error updating request status", Toast.LENGTH_SHORT).show();
            }
        });
    }


    private void rejectRequest(ParseObject request, int position) {
        request.put("status", "rejected");
        request.saveInBackground(e -> {
            if (e == null) {
                Toast.makeText(this, "Request rejected", Toast.LENGTH_SHORT).show();
                requests.remove(position);
                adapter.notifyItemRemoved(position);
            } else {
                Toast.makeText(this, "Error rejecting request", Toast.LENGTH_SHORT).show();
            }
        });
    }
}


