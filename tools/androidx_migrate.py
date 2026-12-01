#!/usr/bin/env python3
"""Миграция OpenHub с android.support.* на AndroidX. Можно запускать повторно."""
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parent.parent

MAP = {
    "android.support.constraint.ConstraintLayout": "androidx.constraintlayout.widget.ConstraintLayout",
    "android.support.customtabs.CustomTabsIntent": "androidx.browser.customtabs.CustomTabsIntent",
    "android.support.design.widget.AppBarLayout": "com.google.android.material.appbar.AppBarLayout",
    "android.support.design.widget.CollapsingToolbarLayout": "com.google.android.material.appbar.CollapsingToolbarLayout",
    "android.support.design.widget.CoordinatorLayout": "androidx.coordinatorlayout.widget.CoordinatorLayout",
    "android.support.design.widget.FloatingActionButton": "com.google.android.material.floatingactionbutton.FloatingActionButton",
    "android.support.design.widget.NavigationView": "com.google.android.material.navigation.NavigationView",
    "android.support.design.widget.Snackbar": "com.google.android.material.snackbar.Snackbar",
    "android.support.design.widget.TabLayout": "com.google.android.material.tabs.TabLayout",
    "android.support.design.widget.TextInputEditText": "com.google.android.material.textfield.TextInputEditText",
    "android.support.design.widget.TextInputLayout": "com.google.android.material.textfield.TextInputLayout",
    "android.support.v4.app.ActivityOptionsCompat": "androidx.core.app.ActivityOptionsCompat",
    "android.support.v4.app.DialogFragment": "androidx.fragment.app.DialogFragment",
    "android.support.v4.app.FragmentManager": "androidx.fragment.app.FragmentManager",
    "android.support.v4.app.FragmentStatePagerAdapter": "androidx.fragment.app.FragmentStatePagerAdapter",
    "android.support.v4.app.Fragment": "androidx.fragment.app.Fragment",
    "android.support.v4.content.res.ResourcesCompat": "androidx.core.content.res.ResourcesCompat",
    "android.support.v4.content.ContextCompat": "androidx.core.content.ContextCompat",
    "android.support.v4.content.FileProvider": "androidx.core.content.FileProvider",
    "android.support.v4.util.Pair": "androidx.core.util.Pair",
    "android.support.v4.view.GravityCompat": "androidx.core.view.GravityCompat",
    "android.support.v4.view.MenuItemCompat": "androidx.core.view.MenuItemCompat",
    "android.support.v4.view.ViewPager": "androidx.viewpager.widget.ViewPager",
    "android.support.v4.widget.DrawerLayout": "androidx.drawerlayout.widget.DrawerLayout",
    "android.support.v4.widget.NestedScrollView": "androidx.core.widget.NestedScrollView",
    "android.support.v4.widget.SwipeRefreshLayout": "androidx.swiperefreshlayout.widget.SwipeRefreshLayout",
    "android.support.v7.app.ActionBarDrawerToggle": "androidx.appcompat.app.ActionBarDrawerToggle",
    "android.support.v7.app.AlertDialog": "androidx.appcompat.app.AlertDialog",
    "android.support.v7.app.AppCompatActivity": "androidx.appcompat.app.AppCompatActivity",
    "android.support.v7.appcompat.R": "androidx.appcompat.R",
    "android.support.v7.preference.PreferenceFragmentCompat": "androidx.preference.PreferenceFragmentCompat",
    "android.support.v7.preference.PreferenceViewHolder": "androidx.preference.PreferenceViewHolder",
    "android.support.v7.preference.Preference": "androidx.preference.Preference",
    "android.support.v7.widget.AppCompatEditText": "androidx.appcompat.widget.AppCompatEditText",
    "android.support.v7.widget.AppCompatImageButton": "androidx.appcompat.widget.AppCompatImageButton",
    "android.support.v7.widget.AppCompatImageView": "androidx.appcompat.widget.AppCompatImageView",
    "android.support.v7.widget.PopupMenu": "androidx.appcompat.widget.PopupMenu",
    "android.support.v7.widget.SearchView": "androidx.appcompat.widget.SearchView",
    "android.support.v7.widget.Toolbar": "androidx.appcompat.widget.Toolbar",
    "android.support.v7.widget.CardView": "androidx.cardview.widget.CardView",
    "android.support.v7.widget.DividerItemDecoration": "androidx.recyclerview.widget.DividerItemDecoration",
    "android.support.v7.widget.LinearLayoutManager": "androidx.recyclerview.widget.LinearLayoutManager",
    "android.support.v7.widget.RecyclerView": "androidx.recyclerview.widget.RecyclerView",
    "android.support.v7.widget.helper.ItemTouchHelper": "androidx.recyclerview.widget.ItemTouchHelper",
    "android.support.test.InstrumentationRegistry": "androidx.test.InstrumentationRegistry",
    "android.support.test.runner.AndroidJUnit4": "androidx.test.runner.AndroidJUnit4",
    "android.support.test.runner.AndroidJUnitRunner": "androidx.test.runner.AndroidJUnitRunner",
}

# НЕ трогаем: android.support.FILE_PROVIDER_PATHS и
# android.support.customtabs.action.CustomTabsService (в AndroidX эти строки прежние).

RULES = [(re.compile(r"(?<![\w.])" + re.escape(old) + r"\b"), new) for old, new in MAP.items()]
ANNOTATION = re.compile(r"(?<![\w.])android\.support\.annotation\.")
PROGUARD_ALL = re.compile(r"android\.support\.\*\*")

NEW_DEPS = '''
    implementation "androidx.legacy:legacy-support-v4:1.0.0"
    implementation "androidx.appcompat:appcompat:1.1.0"
    implementation "androidx.recyclerview:recyclerview:1.1.0"
    implementation "com.google.android.material:material:1.0.0"
    implementation "androidx.cardview:cardview:1.0.0"
    implementation "androidx.preference:preference:1.1.0"
    implementation "androidx.browser:browser:1.0.0"
    implementation "androidx.constraintlayout:constraintlayout:1.1.3"
'''

OLD_DEPS = re.compile(
    r'^[ \t]*implementation "com\.android\.support:'
    r'(?:support-v4|appcompat-v7|recyclerview-v7|design|cardview-v7|support-vector-drawable|'
    r'preference-v7|preference-v14|customtabs):[^\n]*\n'
    r'|^[ \t]*implementation "com\.android\.support\.constraint:constraint-layout:[^\n]*\n',
    re.M)

ESPRESSO = re.compile(
    r"androidTestImplementation\('com\.android\.support\.test\.espresso:espresso-core:2\.2\.2',\s*\{.*?\}\)",
    re.S)


def convert_text(text, is_proguard=False):
    for rx, new in RULES:
        text = rx.sub(new, text)
    text = ANNOTATION.sub("androidx.annotation.", text)
    if is_proguard:
        text = PROGUARD_ALL.sub("androidx.**", text)
    return text


def process_sources():
    changed = 0
    targets = list((ROOT / "app" / "src").rglob("*"))
    targets.append(ROOT / "app" / "proguard-rules.pro")
    for p in targets:
        if not p.is_file() or p.suffix not in {".java", ".xml", ".pro", ".kt"}:
            continue
        old = p.read_text(encoding="utf-8")
        new = convert_text(old, is_proguard=(p.suffix == ".pro"))
        if new != old:
            p.write_text(new, encoding="utf-8")
            changed += 1
    return changed


def process_app_gradle():
    p = ROOT / "app" / "build.gradle"
    s = p.read_text(encoding="utf-8")
    s = convert_text(s)
    if "androidx.appcompat:appcompat" not in s:
        s = OLD_DEPS.sub("", s)
        s = ESPRESSO.sub(
            "androidTestImplementation 'androidx.test.espresso:espresso-core:3.2.0'\n"
            "    androidTestImplementation 'androidx.test:runner:1.2.0'", s)
        marker = "testImplementation 'junit:junit:4.12'"
        assert marker in s, "не нашёл marker в app/build.gradle"
        s = s.replace(marker, marker + "\n" + NEW_DEPS, 1)
    p.write_text(s, encoding="utf-8")


def process_gradle_properties():
    p = ROOT / "gradle.properties"
    s = p.read_text(encoding="utf-8")
    for flag in ("android.useAndroidX=true", "android.enableJetifier=true"):
        if flag not in s:
            s = s.rstrip("\n") + "\n" + flag + "\n"
    s = re.sub(r"(?m)^BUTTERKNIFE_VERSION\s*=.*$", "BUTTERKNIFE_VERSION = 10.2.3", s)
    s = re.sub(r"(?m)^GLIDE_VERSION\s*=.*$", "GLIDE_VERSION=4.11.0", s)
    p.write_text(s, encoding="utf-8")


if __name__ == "__main__":
    print("files changed:", process_sources())
    process_app_gradle()
    process_gradle_properties()
    print("done")
