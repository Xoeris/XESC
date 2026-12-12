package xesc.ai.assistant;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import xesc.R;

/**
 * Universal Assistant bottom-sheet overlay dialog callable from any Xoeris app activity.
 */
public final class AssistantDialog {
    private final Activity activity;
    private final Dialog dialog;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final AssistantSession session;
    private final MsgAdapter adapter = new MsgAdapter();
    private AssistantOrbView orb;
    private TextView statusText;
    private EditText input;
    private RecyclerView list;
    private boolean isBusy = false;

    public static void show(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        new AssistantDialog(activity).display();
    }

    private AssistantDialog(Activity activity) {
        this.activity = activity;
        this.session = new AssistantSession(activity);
        this.dialog = new Dialog(activity);
    }

    private void display() {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View root = LayoutInflater.from(activity).inflate(R.layout.assistant_dialog_sheet, null);
        dialog.setContentView(root);

        Window win = dialog.getWindow();
        if (win != null) {
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            win.setGravity(Gravity.BOTTOM);
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        FrameLayout orbContainer = root.findViewById(R.id.assistant_orb_container);
        orb = new AssistantOrbView(activity);
        orbContainer.addView(orb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        statusText = root.findViewById(R.id.assistant_status);
        input = root.findViewById(R.id.assistant_input);
        list = root.findViewById(R.id.assistant_msg_list);

        LinearLayoutManager lm = new LinearLayoutManager(activity);
        lm.setStackFromEnd(true);
        list.setLayoutManager(lm);
        list.setAdapter(adapter);

        root.findViewById(R.id.assistant_close_btn).setOnClickListener(v -> dialog.dismiss());
        root.findViewById(R.id.assistant_send_btn).setOnClickListener(v -> submit());
        input.setOnEditorActionListener((v, id, e) -> {
            if (id == EditorInfo.IME_ACTION_SEND) {
                submit();
                return true;
            }
            return false;
        });

        dialog.setOnDismissListener(d -> session.stop());

        adapter.add("Hi Acel, Assistant is here on your laptop. How can I help you?", false);
        dialog.show();
        if (win != null) {
            // The backdrop is the screen behind the sheet.
            xime.ui.utils.Window.applyGlassToPanel(win.getDecorView(), activity.getWindow().getDecorView());
        }
    }

    private void submit() {
        String text = input.getText().toString().trim();
        if (text.isEmpty() || isBusy) return;
        input.setText("");
        isBusy = true;
        orb.setMode(AssistantOrbView.LISTENING);
        adapter.add(text, true);
        final int pos = adapter.add("...", false);
        list.scrollToPosition(adapter.getItemCount() - 1);

        session.ask(text, new AssistantSession.Listener() {
            @Override
            public void onThinking() {
                orb.setMode(AssistantOrbView.WORKING);
                statusText.setText("Thinking on laptop...");
            }

            @Override
            public void onReply(String textSoFar, String mood) {
                orb.setMode(AssistantOrbView.SPEAKING);
                orb.setMood(mood);
                adapter.update(pos, textSoFar);
                list.scrollToPosition(adapter.getItemCount() - 1);
                statusText.setText("Assistant (" + mood + ")");
            }

            @Override
            public void onSpoken() {
                orb.setMode(AssistantOrbView.BREATHING);
                statusText.setText("Linked to Laptop");
                isBusy = false;
            }

            @Override
            public void onFailed(String message) {
                orb.setMode(AssistantOrbView.REFUSED);
                adapter.update(pos, "Couldn't reach laptop: " + message);
                statusText.setText("Offline / Error");
                isBusy = false;
            }
        });
    }

    private static final class Msg {
        String text;
        final boolean isMine;
        Msg(String text, boolean isMine) { this.text = text; this.isMine = isMine; }
    }

    private static final class MsgAdapter extends RecyclerView.Adapter<MsgAdapter.VH> {
        private final List<Msg> list = new ArrayList<>();

        int add(String text, boolean mine) {
            list.add(new Msg(text, mine));
            int p = list.size() - 1;
            notifyItemInserted(p);
            return p;
        }

        void update(int pos, String text) {
            if (pos >= 0 && pos < list.size()) {
                list.get(pos).text = text;
                notifyItemChanged(pos);
            }
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.assistant_item_msg, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Msg m = list.get(position);
            holder.text.setText(m.text);
            holder.text.setBackgroundResource(m.isMine ? R.drawable.assistant_bubble_me : R.drawable.assistant_bubble_her);
            holder.text.setTextColor(holder.itemView.getContext().getColor(m.isMine ? R.color.assistant_yellow_on_primary : R.color.assistant_text_primary));
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) holder.text.getLayoutParams();
            lp.gravity = m.isMine ? Gravity.END : Gravity.START;
        }

        @Override
        public int getItemCount() { return list.size(); }

        static final class VH extends RecyclerView.ViewHolder {
            final TextView text;
            VH(View v) { super(v); text = v.findViewById(R.id.assistant_msg_text); }
        }
    }
}
