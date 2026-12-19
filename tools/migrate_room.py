#!/usr/bin/env python3
"""GreenDAO -> Room migration. Usage: python3 tools/migrate_room.py [project_root]"""
import re, sys, pathlib

ROOT = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else '.')
J = ROOT / 'app/src/main/java/com/maohub'
D = J / 'dao'
PKG = 'com.maohub.dao'

ENTITIES = ['Trace', 'TraceUser', 'TraceRepo', 'Bookmark', 'BookMarkUser', 'BookMarkRepo',
            'LocalUser', 'LocalRepo', 'EditDraft', 'MyTrendingLanguage', 'AuthUser']


def rd(p): return p.read_text(encoding='utf-8')
def wr(p, s):
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(s, encoding='utf-8')


def lst(e, col, kind):
    return (f'    @Query("SELECT * FROM {e} ORDER BY `{col}` DESC LIMIT :limit OFFSET :offset")\n'
            f'    List<{e}> listBy{col[0].upper() + col[1:]}(int limit, int offset);\n')


def find(e, col, typ):
    return (f'    @Query("SELECT * FROM {e} WHERE `{col}` = :value LIMIT 1")\n'
            f'    {e} findBy{col[0].upper() + col[1:]}({typ} value);\n')


EXTRAS = {
    'Trace': lst('Trace', 'latestTime', 0) + find('Trace', 'repoId', 'long') + find('Trace', 'userId', 'String'),
    'TraceUser': lst('TraceUser', 'latestTime', 0),
    'TraceRepo': lst('TraceRepo', 'latestTime', 0),
    'Bookmark': lst('Bookmark', 'markTime', 0) + find('Bookmark', 'repoId', 'long') + find('Bookmark', 'userId', 'String'),
    'BookMarkUser': lst('BookMarkUser', 'markTime', 0),
    'BookMarkRepo': lst('BookMarkRepo', 'markTime', 0),
    'EditDraft': '    @Query("SELECT * FROM EditDraft ORDER BY `updateTime` DESC")\n    List<EditDraft> listByUpdateTime();\n',
    'MyTrendingLanguage': '    @Query("SELECT * FROM MyTrendingLanguage ORDER BY `order` ASC")\n    List<MyTrendingLanguage> listByOrder();\n',
    'AuthUser': (
        '    @Query("SELECT * FROM AuthUser WHERE `selected` = 1 LIMIT 1")\n    List<AuthUser> listSelected();\n\n'
        '    @Query("SELECT * FROM AuthUser LIMIT 1")\n    List<AuthUser> listFirst();\n\n'
        '    @Query("UPDATE AuthUser SET `selected` = 0")\n    void unselectAll();\n\n'
        '    @Query("UPDATE AuthUser SET `selected` = 0 WHERE `loginId` = :loginId")\n    void unselectByLoginId(String loginId);\n\n'
        '    @Query("UPDATE AuthUser SET `selected` = 1 WHERE `loginId` = :loginId")\n    void selectByLoginId(String loginId);\n\n'
        '    @Query("DELETE FROM AuthUser WHERE `loginId` = :loginId")\n    void deleteByLoginId(String loginId);\n'),
}

# ---------- 1. entities -> Room ----------
pk = {}
for e in ENTITIES:
    p = D / f'{e}.java'
    s = rd(p)
    m = re.search(r'@Id\s*(?:@NotNull\s*)?private\s+([\w.<>]+)\s+(\w+);', s)
    assert m, f'no @Id in {e}'
    pk[e] = (m.group(1), m.group(2))
    assert 'import org.greenrobot.greendao.annotation.*;' in s, e
    s = s.replace('import org.greenrobot.greendao.annotation.*;',
                  'import androidx.annotation.NonNull;\nimport androidx.room.Entity;\nimport androidx.room.Ignore;\nimport androidx.room.PrimaryKey;')
    s = re.sub(r'^\s*@Generated\s*\n', '', s, flags=re.M)
    s = re.sub(r'@Id\b', '@PrimaryKey', s)
    s = re.sub(r'@NotNull\b', '@NonNull', s)
    s = re.sub(r'^(\s*)(public|protected|private)?\s*' + e + r'\((?!\s*\))',
               lambda mm: f'{mm.group(1)}@Ignore\n{mm.group(1)}{(mm.group(2) + " ") if mm.group(2) else ""}{e}(', s, flags=re.M)
    wr(p, s)

# ---------- 2. drop generated greenDAO classes ----------
for f in D.glob('*.java'):
    if f.stem in ENTITIES:
        continue
    f.unlink()

# ---------- 3. new Room classes ----------
wr(D / 'Converters.java', f'''package {PKG};

import androidx.room.TypeConverter;

import java.util.Date;

public class Converters {{

    @TypeConverter
    public static Date fromTimestamp(Long value) {{
        return value == null ? null : new Date(value);
    }}

    @TypeConverter
    public static Long dateToTimestamp(Date date) {{
        return date == null ? null : date.getTime();
    }}
}}
''')

for e in ENTITIES:
    t, f = pk[e]
    wr(D / f'{e}Dao.java', f'''package {PKG};

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface {e}Dao {{

    @Insert
    long insert({e} entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace({e} entity);

    @Insert
    void insertInTx(List<{e}> entities);

    @Update
    void update({e} entity);

    @Delete
    void delete({e} entity);

    @Query("SELECT * FROM {e} WHERE `{f}` = :key")
    {e} load({t} key);

    @Query("SELECT * FROM {e}")
    List<{e}> loadAll();

    @Query("DELETE FROM {e} WHERE `{f}` = :key")
    void deleteByKey({t} key);

    @Query("DELETE FROM {e}")
    void deleteAll();
{chr(10) + EXTRAS[e] if e in EXTRAS else ''}}}
''')

ents = ', '.join(f'{e}.class' for e in ENTITIES)
abstract = '\n'.join(f'    public abstract {e}Dao {e[0].lower() + e[1:]}Dao();' for e in ENTITIES)
wr(D / 'AppDatabase.java', f'''package {PKG};

import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

@Database(entities = {{{ents}}}, version = 1, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {{

{abstract}
}}
''')

getters = '\n\n'.join(
    f'    public {e}Dao get{e}Dao() {{\n        return db.{e[0].lower() + e[1:]}Dao();\n    }}' for e in ENTITIES)
wr(D / 'DaoSession.java', f'''package {PKG};

public class DaoSession {{

    private final AppDatabase db;

    public DaoSession(AppDatabase db) {{
        this.db = db;
    }}

    public AppDatabase getDatabase() {{
        return db;
    }}

{getters}

    public void runInTx(Runnable runnable) {{
        db.runInTransaction(runnable);
    }}

    public void clear() {{
    }}
}}
''')

# ---------- 4. call sites ----------
def sub(path, pattern, repl, expect=None, flags=re.S):
    s = rd(path)
    s2, n = re.subn(pattern, repl, s, flags=flags)
    if expect is not None:
        assert n == expect, f'{path.name}: {pattern[:50]} matched {n}, expected {expect}'
    if n:
        wr(path, s2)
    return n


def sub_all(pattern, repl, expect):
    total = 0
    for p in J.rglob('*.java'):
        if p.parent == D:
            continue
        s = rd(p)
        s2, n = re.subn(pattern, repl, s)
        if n:
            wr(p, s2)
            total += n
    assert total == expect, f'{pattern[:60]} matched {total}, expected {expect}'


G = r'(daoSession\.get\w+Dao\(\))'
sub_all(G + r'\.queryBuilder\(\)\s*\.orderDesc\(\w+Dao\.Properties\.(\w)(\w*)\)\s*\.offset\(([^\n]+?)\)\s*\.limit\(([^\n]+?)\)\s*\.list\(\)',
        lambda m: f'{m.group(1)}.listBy{m.group(2).upper()}{m.group(3)}({m.group(5)}, {m.group(4)})', 6)
sub_all(G + r'\.queryBuilder\(\)\s*\.orderDesc\(\w+Dao\.Properties\.(\w)(\w*)\)\s*\.limit\((\d+)\)\s*\.list\(\)',
        lambda m: f'{m.group(1)}.listBy{m.group(2).upper()}{m.group(3)}({m.group(4)}, 0)', 1)
sub_all(G + r'\.queryBuilder\(\)\s*\.orderDesc\(\w+Dao\.Properties\.(\w)(\w*)\)\s*\.list\(\)',
        lambda m: f'{m.group(1)}.listBy{m.group(2).upper()}{m.group(3)}()', 1)
sub_all(G + r'\.queryBuilder\(\)\s*\.orderAsc\(\w+Dao\.Properties\.(\w)(\w*)\)\s*\.list\(\)',
        lambda m: f'{m.group(1)}.listBy{m.group(2).upper()}{m.group(3)}()', 2)

# where(...eq(X)).unique()
cnt = 0
for p in J.rglob('*.java'):
    if p.parent == D:
        continue
    s = rd(p)
    pat = re.compile(G + r'\.queryBuilder\(\)\s*\.where\(\w+Dao\.Properties\.(\w)(\w*)\.eq\(')
    out, pos = [], 0
    while True:
        m = pat.search(s, pos)
        if not m:
            out.append(s[pos:])
            break
        i, depth = m.end(), 1
        while depth:
            depth += {'(': 1, ')': -1}.get(s[i], 0)
            i += 1
        arg = s[m.end():i - 1]
        m2 = re.compile(r'\)\s*\.unique\(\)').match(s, i)
        assert m2, f'{p.name}: unique() not found after where'
        out.append(s[pos:m.start()])
        out.append(f'{m.group(1)}.findBy{m.group(2).upper()}{m.group(3)}({arg})')
        pos = m2.end()
        cnt += 1
    if len(out) > 1:
        wr(p, ''.join(out))
assert cnt == 6, f"where/unique matched {cnt}, expected 6"

sp = J / 'mvp/presenter/SplashPresenter.java'
sub(sp, r'authUserDao\.queryBuilder\(\)\s*\.where\(AuthUserDao\.Properties\.Selected\.eq\(true\)\)\s*\.limit\(1\)\s*\.list\(\)',
    'authUserDao.listSelected()', 1)
sub(sp, r'authUserDao\.queryBuilder\(\)\s*\.limit\(1\)\s*\.list\(\)', 'authUserDao.listFirst()', 1)

sub(J / 'mvp/presenter/MainPresenter.java',
    r'String removeSelectSql = .*?getDatabase\(\)\.execSQL\(selectSql\);',
    'daoSession.getAuthUserDao().unselectByLoginId(AppData.INSTANCE.getLoggedUser().getLogin());\n'
    '        daoSession.getAuthUserDao().selectByLoginId(loginId);', 1)
sub(J / 'mvp/presenter/LoginPresenter.java',
    r'String updateSql = .*?getDatabase\(\)\.execSQL\(deleteExistsSql\);',
    'daoSession.getAuthUserDao().unselectAll();\n'
    '        daoSession.getAuthUserDao().deleteByLoginId(userInfo.getLogin());', 1)

bp = J / 'mvp/presenter/base/BasePresenter.java'
sub(bp, r'daoSession\.rxTx\(\)\.run\(runnable\)\.subscribe\(\);', 'daoSession.runInTx(runnable);')

am = J / 'inject/module/AppModule.java'
s = rd(am)
s = s.replace('import com.maohub.dao.DBOpenHelper;\n', 'import androidx.room.Room;\nimport com.maohub.dao.AppDatabase;\n')
s = s.replace('import com.maohub.dao.DaoMaster;\n', '')
s, n = re.subn(r'DBOpenHelper helper = .*?return daoMaster\.newSession\(\);',
               'application.deleteDatabase(AppConfig.DB_NAME);\n'
               '        AppDatabase db = Room.databaseBuilder(application, AppDatabase.class, AppConfig.DB_NAME + "_room")\n'
               '                .allowMainThreadQueries()\n'
               '                .fallbackToDestructiveMigration()\n'
               '                .build();\n'
               '        return new DaoSession(db);', s, flags=re.S)
assert n == 1, 'AppModule'
wr(am, s)

# ---------- 5. gradle ----------
ag = ROOT / 'app/build.gradle'
s = rd(ag)
s, n = re.subn(r'implementation "org\.greenrobot:greendao:\$\{GREEN_DAO_VERSION\}"',
               'implementation "androidx.room:room-runtime:2.6.1"\n'
               '    annotationProcessor "androidx.room:room-compiler:2.6.1"', s)
assert n == 1, 'build.gradle greendao line'
wr(ag, s)
gp = ROOT / 'gradle.properties'
s = rd(gp)
s = re.sub(r'^GREEN_DAO_VERSION.*\n', '', s, flags=re.M)
wr(gp, s)

# ---------- 6. leftovers check ----------
bad = []
for p in J.rglob('*.java'):
    t = rd(p)
    for needle in ('greenrobot.greendao', 'queryBuilder', 'DaoMaster', 'DBOpenHelper', '.Properties.', 'getTablename'):
        if needle in t:
            bad.append(f'{p.relative_to(ROOT)}: {needle}')
if bad:
    print('LEFTOVERS:\n' + '\n'.join(bad))
    sys.exit(1)
print('OK')
