package com.fongmi.android.tv.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewbinding.ViewBinding;

import com.fongmi.android.tv.Product;
import com.fongmi.android.tv.api.config.VodConfig;
import com.fongmi.android.tv.bean.Filter;
import com.fongmi.android.tv.bean.Result;
import com.fongmi.android.tv.bean.Site;
import com.fongmi.android.tv.bean.Style;
import com.fongmi.android.tv.bean.Value;
import com.fongmi.android.tv.bean.Vod;
import com.fongmi.android.tv.databinding.FragmentTypeBinding;
import com.fongmi.android.tv.model.SiteViewModel;
import com.fongmi.android.tv.ui.activity.SearchActivity;
import com.fongmi.android.tv.ui.activity.VideoActivity;
import com.fongmi.android.tv.ui.adapter.VodAdapter;
import com.fongmi.android.tv.ui.base.BaseFragment;
import com.fongmi.android.tv.ui.custom.CustomScroller;
import com.fongmi.android.tv.utils.ResUtil;

import java.util.HashMap;
import java.util.List;

public class TypeFragment extends BaseFragment implements CustomScroller.Callback, VodAdapter.OnClickListener, SwipeRefreshLayout.OnRefreshListener {

    private HashMap<String, String> mExtends;
    private FragmentTypeBinding mBinding;
    private CustomScroller mScroller;
    private SiteViewModel mViewModel;
    private VodAdapter mAdapter;

    public static TypeFragment newInstance(String key, String typeId, Style style, HashMap<String, String> extend, boolean folder, int y) {
        Bundle args = new Bundle();
        args.putInt("y", y);
        args.putString("key", key);
        args.putString("typeId", typeId);
        args.putBoolean("folder", folder);
        args.putParcelable("style", style);
        args.putSerializable("extend", extend);
        TypeFragment fragment = new TypeFragment();
        fragment.setArguments(args);
        return fragment;
    }

    private String getKey() {
        return getArguments().getString("key");
    }

    private String getTypeId() {
        return getArguments().getString("typeId");
    }

    private Style getStyle() {
        return isFolder() ? Style.list() : getSite().getStyle(getArguments().getParcelable("style"));
    }

    private HashMap<String, String> getExtend() {
        return (HashMap<String, String>) getArguments().getSerializable("extend");
    }

    private int getY() {
        return getArguments().getInt("y");
    }

    private boolean isFolder() {
        return getArguments().getBoolean("folder");
    }

    private boolean isHome() {
        return "home".equals(getTypeId());
    }

    private Site getSite() {
        return VodConfig.get().getSite(getKey());
    }

    private FolderFragment getParent() {
        return (FolderFragment) getParentFragment();
    }

    @Override
    protected ViewBinding getBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return mBinding = FragmentTypeBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        mBinding.progressLayout.showProgress();
        mScroller = new CustomScroller(this);
        mExtends = getExtend();
        setRecyclerView();
        setViewModel();
        getVideo();
        clipToFullRows();
    }

    /**
     * 让列表只露出整行，不露"半行残条"。
     * <p>横屏手机可用高度很紧：1080px 高的屏幕扣掉状态栏、底部导航 56dp、工具栏、分类 Tab
     * 之后只剩约 188dp。而单个 item（图 134dp + 名称 26dp + 上下 margin 16dp）约 176dp，
     * 于是第二行常常只露出十几到几十 px —— 因为 {@code image} 有
     * {@code background=@color/black_20}，这几十 px 就被画成一条深灰横条，
     * 视觉上就是"一行之后多了一条横杠、像断层"。
     * <p>更糟的是这条残条的高度取决于是不是扣掉了导航栏：API 28/29 的
     * {@code getMetrics().widthPixels} 已扣导航栏，item 更矮，第二行露出约 37px（明显横条）；
     * API 30+ 的 {@code getBounds()} 含导航栏，item 更高，只露出约 4px（几乎看不见）。
     * 这就是"只有安卓 9/10 能看见横杠"的直接原因。
     * <p>做法：把 recycler 的可用高度裁到 item 高度的整数倍，多出来的那点余量变成留白，
     * 不再让下一行以残条形式出现。用 layout 后的实际高度计算，旋转、改分辨率都会重新算。
     */
    private boolean rowsClipped;

    private void clipToFullRows() {
        mBinding.recycler.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (rowsClipped) return;
            int height = b - t;
            if (height <= 0) return;
            Style style = mAdapter == null ? null : mAdapter.getStyle();
            if (style == null || style.isList()) return;
            int[] size = Product.getSpec(requireActivity(), style);
            int itemHeight = size[1] + ResUtil.dp2px(26) + ResUtil.dp2px(16);
            if (itemHeight <= 0) return;
            int rows = height / itemHeight;
            if (rows < 1) return;
            int target = rows * itemHeight;
            // 余量太小说明本来就贴齐，不必动；否则把余量留白，别让下一行以残条出现。
            if (height - target < ResUtil.dp2px(8)) return;
            rowsClipped = true;
            ViewGroup.LayoutParams params = mBinding.recycler.getLayoutParams();
            params.height = target;
            mBinding.recycler.setLayoutParams(params);
        });
    }

    @Override
    protected void initEvent() {
        mBinding.swipeLayout.setOnRefreshListener(this);
        mBinding.recycler.addOnScrollListener(mScroller);
    }

    private void setRecyclerView() {
        mBinding.recycler.setTranslationY(-ResUtil.dp2px(getY()));
        mBinding.recycler.setHasFixedSize(true);
        setStyle(getStyle());
    }

    private void setStyle(Style style) {
        mBinding.recycler.setAdapter(mAdapter = new VodAdapter(this, style, Product.getSpec(requireActivity(), style)));
        mBinding.recycler.setLayoutManager(style.isList() ? new LinearLayoutManager(requireActivity()) : new GridLayoutManager(getContext(), Product.getColumn(requireActivity(), style)));
    }

    /**
     * 强制改分辨率/密度、切换深浅色、动态改字号之后，屏幕宽度与密度都变了，
     * 但 HomeActivity 的清单里声明了 configChanges="screenSize|smallestScreenSize|screenLayout|orientation"，
     * Activity 不会重建，Fragment 也就不会重新走 initView -> setStyle。
     * 结果就是列数停在旧值、item 宽度停在旧值，列表右侧被裁掉。
     * 这里由配置变化统一触发一次重算：重建 LayoutManager + 重算 item 尺寸。
     */
    public void resetLayout() {
        if (mBinding == null || mAdapter == null) return;
        Style style = mAdapter.getStyle();
        mBinding.recycler.setLayoutManager(style.isList() ? new LinearLayoutManager(requireActivity()) : new GridLayoutManager(getContext(), Product.getColumn(requireActivity(), style)));
        mAdapter.updateSize(requireActivity());
        // 行高裁切是按"上一次布局的高度"算的，分辨率/方向一变必须放开重算，
        // 并把 recycler 还原成 match_parent，让它在新的可用高度上重新量一次。
        rowsClipped = false;
        ViewGroup.LayoutParams params = mBinding.recycler.getLayoutParams();
        params.height = ViewGroup.LayoutParams.MATCH_PARENT;
        mBinding.recycler.setLayoutParams(params);
    }

    private void setViewModel() {
        mViewModel = new ViewModelProvider(this).get(SiteViewModel.class);
        mViewModel.getResult().observe(getViewLifecycleOwner(), this::setAdapter);
    }

    private void getHome() {
        mAdapter.clear(() -> mViewModel.homeContent());
    }

    private void getVideo() {
        mScroller.reset();
        mAdapter.clear(() -> {
            if (!mBinding.swipeLayout.isRefreshing()) mBinding.progressLayout.showProgress();
            if (isHome()) setAdapter(getParent().getResult());
            else getVideo(getTypeId(), "1");
        });
    }

    private void getVideo(String typeId, String page) {
        mViewModel.categoryContent(getKey(), typeId, page, true, mExtends);
    }

    private void setAdapter(Result result) {
        boolean first = mScroller.first();
        int size = result.getList().size();
        mBinding.progressLayout.showContent(first, size);
        mBinding.swipeLayout.setRefreshing(false);
        mScroller.endLoading(result);
        if (size > 0) addVideo(result);
    }

    private void addVideo(Result result) {
        Style style = result.getVod().getStyle(getStyle());
        if (!style.equals(mAdapter.getStyle())) setStyle(style);
        mAdapter.addAll(result.getList(), this::checkMore);
    }

    private void checkMore() {
        mBinding.recycler.post(() -> {
            if (isHome()) return;
            mScroller.checkMore(mBinding.recycler);
        });
    }

    public void scrollToTop() {
        mBinding.recycler.smoothScrollToPosition(0);
    }

    public void setFilter(String key, Value value) {
        if (value.isSelected()) mExtends.put(key, value.getV());
        else mExtends.remove(key);
        onRefresh();
    }

    public List<Filter> getFilters() {
        return getParent().getType().getFilters().stream().map(this::copyFilter).toList();
    }

    private Filter copyFilter(Filter filter) {
        Filter copy = filter.copy();
        Value selected = mExtends.containsKey(copy.getKey()) ? Value.create(mExtends.get(copy.getKey())) : null;
        copy.getValue().forEach(value -> value.setSelected(value.equals(selected)));
        return copy;
    }

    @Override
    public void onRefresh() {
        if (isHome()) getHome();
        else getVideo();
    }

    @Override
    public boolean onLoadMore(String page) {
        if (isHome()) return false;
        getVideo(getTypeId(), page);
        return true;
    }

    @Override
    public void onItemClick(Vod item) {
        if (item.isAction()) {
            new ViewModelProvider(requireActivity()).get(SiteViewModel.class).action(getKey(), item.getAction());
        } else if (item.isFolder()) {
            getParent().openFolder(item.getId(), mExtends);
        } else {
            if (getSite().isIndex()) SearchActivity.start(requireActivity(), item.getName());
            else VideoActivity.start(requireActivity(), getKey(), item, isFolder() ? item.getName() : null);
        }
    }

    @Override
    public boolean onLongClick(Vod item) {
        if (item.isAction() || item.isFolder()) return false;
        SearchActivity.start(requireActivity(), item.getName());
        return true;
    }
}
