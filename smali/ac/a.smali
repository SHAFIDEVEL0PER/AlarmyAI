.class public final Lac/a;
.super Ljava/lang/Object;
.source "SourceFile"


# annotations
.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000(\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\u0018\u0002\n\u0002\u0008\u0003\n\u0002\u0018\u0002\n\u0002\u0008\u0004\n\u0002\u0018\u0002\n\u0002\u0008\u0005\n\u0002\u0018\u0002\n\u0002\u0008\u0006\u0018\u00002\u00020\u0001B\u001f\u0012\u0006\u0010\u000e\u001a\u00020\u000b\u0012\u0006\u0010\u0010\u001a\u00020\u000b\u0012\u0006\u0010\u0014\u001a\u00020\u0011\u00a2\u0006\u0004\u0008\u0015\u0010\u0016J\u0013\u0010\u0003\u001a\u00020\u0002H\u0082@\u00f8\u0001\u0000\u00a2\u0006\u0004\u0008\u0003\u0010\u0004J\u0013\u0010\u0005\u001a\u00020\u0002H\u0082@\u00f8\u0001\u0000\u00a2\u0006\u0004\u0008\u0005\u0010\u0004J\u001b\u0010\u0008\u001a\u00020\u00022\u0006\u0010\u0007\u001a\u00020\u0006H\u0082@\u00f8\u0001\u0000\u00a2\u0006\u0004\u0008\u0008\u0010\tJ\u0013\u0010\n\u001a\u00020\u0002H\u0086@\u00f8\u0001\u0000\u00a2\u0006\u0004\u0008\n\u0010\u0004R\u0014\u0010\u000e\u001a\u00020\u000b8\u0002X\u0082\u0004\u00a2\u0006\u0006\n\u0004\u0008\u000c\u0010\rR\u0014\u0010\u0010\u001a\u00020\u000b8\u0002X\u0082\u0004\u00a2\u0006\u0006\n\u0004\u0008\u000f\u0010\rR\u0014\u0010\u0014\u001a\u00020\u00118\u0002X\u0082\u0004\u00a2\u0006\u0006\n\u0004\u0008\u0012\u0010\u0013\u0082\u0002\u0004\n\u0002\u0008\u0019\u00a8\u0006\u0017"
    }
    d2 = {
        "Lac/a;",
        "",
        "Lz60/h0;",
        "e",
        "(Le70/d;)Ljava/lang/Object;",
        "g",
        "Lhc/f$a;",
        "key",
        "f",
        "(Lhc/f$a;Le70/d;)Ljava/lang/Object;",
        "d",
        "Lcc/f;",
        "a",
        "Lcc/f;",
        "source",
        "b",
        "destination",
        "Lec/a;",
        "c",
        "Lec/a;",
        "logger",
        "<init>",
        "(Lcc/f;Lcc/f;Lec/a;)V",
        "android_release"
    }
    k = 0x1
    mv = {
        0x1,
        0x8,
        0x0
    }
.end annotation


# instance fields
.field private final a:Lcc/f;

.field private final b:Lcc/f;

.field private final c:Lec/a;


# direct methods
.method public constructor <init>(Lcc/f;Lcc/f;Lec/a;)V
    .locals 1

    const-string v0, "source"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/x;->j(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v0, "destination"

    invoke-static {p2, v0}, Lkotlin/jvm/internal/x;->j(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v0, "logger"

    invoke-static {p3, v0}, Lkotlin/jvm/internal/x;->j(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lac/a;->a:Lcc/f;

    iput-object p2, p0, Lac/a;->b:Lcc/f;

    iput-object p3, p0, Lac/a;->c:Lec/a;

    return-void
.end method

.method public static final synthetic a(Lac/a;Le70/d;)Ljava/lang/Object;
    .locals 0

    invoke-direct {p0, p1}, Lac/a;->e(Le70/d;)Ljava/lang/Object;

    move-result-object p0

    return-object p0
.end method

.method public static final synthetic b(Lac/a;Lhc/f$a;Le70/d;)Ljava/lang/Object;
    .locals 0

    invoke-direct {p0, p1, p2}, Lac/a;->f(Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p0

    return-object p0
.end method

.method public static final synthetic c(Lac/a;Le70/d;)Ljava/lang/Object;
    .locals 0

    invoke-direct {p0, p1}, Lac/a;->g(Le70/d;)Ljava/lang/Object;

    move-result-object p0

    return-object p0
.end method

.method private final e(Le70/d;)Ljava/lang/Object;
    .locals 17
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Le70/d<",
            "-",
            "Lz60/h0;",
            ">;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    move-object/from16 v1, p0

    move-object/from16 v0, p1

    instance-of v2, v0, Lac/a$b;

    if-eqz v2, :cond_0

    move-object v2, v0

    check-cast v2, Lac/a$b;

    iget v3, v2, Lac/a$b;->u:I

    const/high16 v4, -0x80000000

    and-int v5, v3, v4

    if-eqz v5, :cond_0

    sub-int/2addr v3, v4

    iput v3, v2, Lac/a$b;->u:I

    goto :goto_0

    :cond_0
    new-instance v2, Lac/a$b;

    invoke-direct {v2, v1, v0}, Lac/a$b;-><init>(Lac/a;Le70/d;)V

    :goto_0
    iget-object v0, v2, Lac/a$b;->s:Ljava/lang/Object;

    invoke-static {}, Lf70/b;->f()Ljava/lang/Object;

    move-result-object v3

    iget v4, v2, Lac/a$b;->u:I

    const/4 v5, 0x4

    const/4 v6, 0x3

    const/4 v7, 0x2

    const/4 v8, 0x1

    if-eqz v4, :cond_5

    if-eq v4, v8, :cond_4

    if-eq v4, v7, :cond_3

    if-eq v4, v6, :cond_2

    if-ne v4, v5, :cond_1

    iget-object v2, v2, Lac/a$b;->l:Ljava/lang/Object;

    check-cast v2, Lac/a;

    :try_start_0
    invoke-static {v0}, Lz60/t;->b(Ljava/lang/Object;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    goto/16 :goto_8

    :catch_0
    move-exception v0

    goto/16 :goto_7

    :cond_1
    new-instance v0, Ljava/lang/IllegalStateException;

    const-string v2, "call to \'resume\' before \'invoke\' with coroutine"

    invoke-direct {v0, v2}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_2
    iget v4, v2, Lac/a$b;->r:I

    iget-object v8, v2, Lac/a$b;->q:Ljava/lang/Object;

    check-cast v8, Lic/a;

    iget-object v9, v2, Lac/a$b;->p:Ljava/lang/Object;

    check-cast v9, Ljava/util/Iterator;

    iget-object v10, v2, Lac/a$b;->o:Ljava/lang/Object;

    check-cast v10, Ljava/util/List;

    iget-object v11, v2, Lac/a$b;->n:Ljava/lang/Object;

    check-cast v11, Ljava/lang/String;

    iget-object v12, v2, Lac/a$b;->m:Ljava/lang/Object;

    check-cast v12, Ljava/util/Iterator;

    iget-object v13, v2, Lac/a$b;->l:Ljava/lang/Object;

    check-cast v13, Lac/a;

    :try_start_1
    invoke-static {v0}, Lz60/t;->b(Ljava/lang/Object;)V
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_1

    move-object v8, v12

    move-object v12, v11

    move v11, v4

    move-object v4, v3

    move-object v3, v2

    move-object v2, v13

    goto/16 :goto_5

    :catch_1
    move-exception v0

    move-object/from16 v16, v13

    move-object v13, v0

    move-object v0, v11

    move v11, v4

    move-object v4, v3

    move-object v3, v2

    move-object/from16 v2, v16

    goto/16 :goto_6

    :cond_3
    iget-object v4, v2, Lac/a$b;->n:Ljava/lang/Object;

    check-cast v4, Ljava/lang/String;

    iget-object v8, v2, Lac/a$b;->m:Ljava/lang/Object;

    check-cast v8, Ljava/util/Iterator;

    iget-object v9, v2, Lac/a$b;->l:Ljava/lang/Object;

    check-cast v9, Lac/a;

    :try_start_2
    invoke-static {v0}, Lz60/t;->b(Ljava/lang/Object;)V
    :try_end_2
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_2} :catch_2

    move-object/from16 v16, v3

    move-object v3, v2

    move-object v2, v9

    :goto_1
    move-object v9, v8

    move-object v8, v4

    move-object/from16 v4, v16

    goto/16 :goto_4

    :catch_2
    move-exception v0

    move-object v2, v9

    goto/16 :goto_7

    :cond_4
    iget-object v4, v2, Lac/a$b;->l:Ljava/lang/Object;

    check-cast v4, Lac/a;

    :try_start_3
    invoke-static {v0}, Lz60/t;->b(Ljava/lang/Object;)V
    :try_end_3
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_3} :catch_3

    goto :goto_2

    :catch_3
    move-exception v0

    move-object v2, v4

    goto/16 :goto_7

    :cond_5
    invoke-static {v0}, Lz60/t;->b(Ljava/lang/Object;)V

    :try_start_4
    iget-object v0, v1, Lac/a;->a:Lcc/f;

    iput-object v1, v2, Lac/a$b;->l:Ljava/lang/Object;

    iput v8, v2, Lac/a$b;->u:I

    invoke-virtual {v0, v2}, Lcc/f;->c(Le70/d;)Ljava/lang/Object;

    move-result-object v0
    :try_end_4
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_4} :catch_5

    if-ne v0, v3, :cond_6

    return-object v3

    :cond_6
    move-object v4, v1

    :goto_2
    :try_start_5
    iget-object v0, v4, Lac/a;->a:Lcc/f;

    invoke-virtual {v0}, Lcc/f;->a()Ljava/util/List;

    move-result-object v0

    const-string v8, "null cannot be cast to non-null type kotlin.collections.List<kotlin.String>"

    invoke-static {v0, v8}, Lkotlin/jvm/internal/x;->h(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result v8

    if-eqz v8, :cond_7

    iget-object v0, v4, Lac/a;->a:Lcc/f;

    invoke-virtual {v0}, Lcc/f;->m()V

    sget-object v0, Lz60/h0;->a:Lz60/h0;

    return-object v0

    :cond_7
    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0
    :try_end_5
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_5} :catch_3

    move-object v8, v0

    move-object v0, v2

    move-object v2, v4

    :goto_3
    :try_start_6
    invoke-interface {v8}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    const/4 v9, 0x0

    if-eqz v4, :cond_b

    invoke-interface {v8}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/lang/String;

    iget-object v10, v2, Lac/a;->a:Lcc/f;

    iput-object v2, v0, Lac/a$b;->l:Ljava/lang/Object;

    iput-object v8, v0, Lac/a$b;->m:Ljava/lang/Object;

    iput-object v4, v0, Lac/a$b;->n:Ljava/lang/Object;

    iput-object v9, v0, Lac/a$b;->o:Ljava/lang/Object;

    iput-object v9, v0, Lac/a$b;->p:Ljava/lang/Object;

    iput-object v9, v0, Lac/a$b;->q:Ljava/lang/Object;

    iput v7, v0, Lac/a$b;->u:I

    invoke-virtual {v10, v4, v0}, Lcc/f;->b(Ljava/lang/Object;Le70/d;)Ljava/lang/Object;

    move-result-object v9

    if-ne v9, v3, :cond_8

    return-object v3

    :cond_8
    move-object/from16 v16, v3

    move-object v3, v0

    move-object v0, v9

    goto :goto_1

    :goto_4
    check-cast v0, Ljava/lang/String;

    new-instance v10, Lorg/json/JSONArray;

    invoke-direct {v10, v0}, Lorg/json/JSONArray;-><init>(Ljava/lang/String;)V

    invoke-static {v10}, Lmc/s;->h(Lorg/json/JSONArray;)Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v10

    const/4 v11, 0x0

    move-object v12, v8

    move-object v8, v9

    move-object v9, v10

    move-object v10, v0

    :cond_9
    :goto_5
    invoke-interface {v9}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_a

    invoke-interface {v9}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    move-object v13, v0

    check-cast v13, Lic/a;
    :try_end_6
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_6} :catch_0

    add-int/lit8 v11, v11, 0x1

    :try_start_7
    iget-object v0, v2, Lac/a;->b:Lcc/f;

    iput-object v2, v3, Lac/a$b;->l:Ljava/lang/Object;

    iput-object v8, v3, Lac/a$b;->m:Ljava/lang/Object;

    iput-object v12, v3, Lac/a$b;->n:Ljava/lang/Object;

    iput-object v10, v3, Lac/a$b;->o:Ljava/lang/Object;

    iput-object v9, v3, Lac/a$b;->p:Ljava/lang/Object;

    iput-object v13, v3, Lac/a$b;->q:Ljava/lang/Object;

    iput v11, v3, Lac/a$b;->r:I

    iput v6, v3, Lac/a$b;->u:I

    invoke-virtual {v0, v13, v3}, Lcc/f;->e(Lic/a;Le70/d;)Ljava/lang/Object;

    move-result-object v0
    :try_end_7
    .catch Ljava/lang/Exception; {:try_start_7 .. :try_end_7} :catch_4

    if-ne v0, v4, :cond_9

    return-object v4

    :catch_4
    move-exception v0

    move-object/from16 v16, v13

    move-object v13, v0

    move-object v0, v12

    move-object v12, v8

    move-object/from16 v8, v16

    :goto_6
    :try_start_8
    iget-object v14, v2, Lac/a;->c:Lec/a;

    new-instance v15, Ljava/lang/StringBuilder;

    invoke-direct {v15}, Ljava/lang/StringBuilder;-><init>()V

    const-string v6, "can\'t move event ("

    invoke-virtual {v15, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v15, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v6, ") from file "

    invoke-virtual {v15, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v15, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v6, ": "

    invoke-virtual {v15, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v13}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v6

    invoke-virtual {v15, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v15}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    invoke-interface {v14, v6}, Lec/a;->d(Ljava/lang/String;)V

    move-object v8, v12

    const/4 v6, 0x3

    move-object v12, v0

    goto :goto_5

    :cond_a
    iget-object v0, v2, Lac/a;->c:Lec/a;

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    const-string v9, "Migrated "

    invoke-virtual {v6, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v11}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const/16 v9, 0x2f

    invoke-virtual {v6, v9}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    invoke-interface {v10}, Ljava/util/List;->size()I

    move-result v9

    invoke-virtual {v6, v9}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v9, " events from "

    invoke-virtual {v6, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    invoke-interface {v0, v6}, Lec/a;->b(Ljava/lang/String;)V

    iget-object v0, v2, Lac/a;->a:Lcc/f;

    invoke-virtual {v0, v12}, Lcc/f;->i(Ljava/lang/String;)Z

    move-object v0, v3

    move-object v3, v4

    const/4 v6, 0x3

    goto/16 :goto_3

    :cond_b
    iget-object v4, v2, Lac/a;->a:Lcc/f;

    invoke-virtual {v4}, Lcc/f;->m()V

    iget-object v4, v2, Lac/a;->b:Lcc/f;

    iput-object v2, v0, Lac/a$b;->l:Ljava/lang/Object;

    iput-object v9, v0, Lac/a$b;->m:Ljava/lang/Object;

    iput-object v9, v0, Lac/a$b;->n:Ljava/lang/Object;

    iput-object v9, v0, Lac/a$b;->o:Ljava/lang/Object;

    iput-object v9, v0, Lac/a$b;->p:Ljava/lang/Object;

    iput-object v9, v0, Lac/a$b;->q:Ljava/lang/Object;

    iput v5, v0, Lac/a$b;->u:I

    invoke-virtual {v4, v0}, Lcc/f;->c(Le70/d;)Ljava/lang/Object;

    move-result-object v0
    :try_end_8
    .catch Ljava/lang/Exception; {:try_start_8 .. :try_end_8} :catch_0

    if-ne v0, v3, :cond_c

    return-object v3

    :catch_5
    move-exception v0

    move-object v2, v1

    :goto_7
    iget-object v2, v2, Lac/a;->c:Lec/a;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "can\'t move event files: "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v2, v0}, Lec/a;->d(Ljava/lang/String;)V

    :cond_c
    :goto_8
    sget-object v0, Lz60/h0;->a:Lz60/h0;

    return-object v0
.end method

.method private final f(Lhc/f$a;Le70/d;)Ljava/lang/Object;
    .locals 8
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Lhc/f$a;",
            "Le70/d<",
            "-",
            "Lz60/h0;",
            ">;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    instance-of v0, p2, Lac/a$c;

    if-eqz v0, :cond_0

    move-object v0, p2

    check-cast v0, Lac/a$c;

    iget v1, v0, Lac/a$c;->p:I

    const/high16 v2, -0x80000000

    and-int v3, v1, v2

    if-eqz v3, :cond_0

    sub-int/2addr v1, v2

    iput v1, v0, Lac/a$c;->p:I

    goto :goto_0

    :cond_0
    new-instance v0, Lac/a$c;

    invoke-direct {v0, p0, p2}, Lac/a$c;-><init>(Lac/a;Le70/d;)V

    :goto_0
    iget-object p2, v0, Lac/a$c;->n:Ljava/lang/Object;

    invoke-static {}, Lf70/b;->f()Ljava/lang/Object;

    move-result-object v1

    iget v2, v0, Lac/a$c;->p:I

    const-string v3, ": "

    const/4 v4, 0x2

    const/4 v5, 0x1

    if-eqz v2, :cond_3

    if-eq v2, v5, :cond_2

    if-ne v2, v4, :cond_1

    iget-object p1, v0, Lac/a$c;->m:Ljava/lang/Object;

    check-cast p1, Lhc/f$a;

    iget-object v0, v0, Lac/a$c;->l:Ljava/lang/Object;

    check-cast v0, Lac/a;

    :try_start_0
    invoke-static {p2}, Lz60/t;->b(Ljava/lang/Object;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    goto/16 :goto_4

    :catch_0
    move-exception p2

    goto/16 :goto_3

    :cond_1
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string p2, "call to \'resume\' before \'invoke\' with coroutine"

    invoke-direct {p1, p2}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    :cond_2
    iget-object p1, v0, Lac/a$c;->m:Ljava/lang/Object;

    check-cast p1, Lhc/f$a;

    iget-object v2, v0, Lac/a$c;->l:Ljava/lang/Object;

    check-cast v2, Lac/a;

    :try_start_1
    invoke-static {p2}, Lz60/t;->b(Ljava/lang/Object;)V
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_1

    goto/16 :goto_2

    :catch_1
    move-exception p2

    move-object v0, v2

    goto :goto_1

    :cond_3
    invoke-static {p2}, Lz60/t;->b(Ljava/lang/Object;)V

    :try_start_2
    iget-object p2, p0, Lac/a;->a:Lcc/f;

    invoke-virtual {p2, p1}, Lcc/f;->l(Lhc/f$a;)Ljava/lang/String;

    move-result-object p2

    if-nez p2, :cond_4

    sget-object p1, Lz60/h0;->a:Lz60/h0;

    return-object p1

    :catch_2
    move-exception p2

    move-object v0, p0

    goto :goto_3

    :cond_4
    iget-object v2, p0, Lac/a;->b:Lcc/f;

    invoke-virtual {v2, p1}, Lcc/f;->l(Lhc/f$a;)Ljava/lang/String;

    move-result-object v2
    :try_end_2
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_2} :catch_2

    if-nez v2, :cond_5

    :try_start_3
    iget-object v2, p0, Lac/a;->c:Lec/a;

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    const-string v7, "Migrating "

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v7, " with value "

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    invoke-interface {v2, v6}, Lec/a;->b(Ljava/lang/String;)V

    iget-object v2, p0, Lac/a;->b:Lcc/f;

    iput-object p0, v0, Lac/a$c;->l:Ljava/lang/Object;

    iput-object p1, v0, Lac/a$c;->m:Ljava/lang/Object;

    iput v5, v0, Lac/a$c;->p:I

    invoke-virtual {v2, p1, p2, v0}, Lcc/f;->d(Lhc/f$a;Ljava/lang/String;Le70/d;)Ljava/lang/Object;

    move-result-object p2
    :try_end_3
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_3} :catch_3

    if-ne p2, v1, :cond_5

    return-object v1

    :catch_3
    move-exception p2

    move-object v0, p0

    :goto_1
    :try_start_4
    iget-object v1, v0, Lac/a;->c:Lec/a;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "can\'t write destination "

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {v2, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-interface {v1, p2}, Lec/a;->d(Ljava/lang/String;)V

    sget-object p1, Lz60/h0;->a:Lz60/h0;
    :try_end_4
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_4} :catch_0

    return-object p1

    :cond_5
    move-object v2, p0

    :goto_2
    :try_start_5
    iget-object p2, v2, Lac/a;->a:Lcc/f;

    iput-object v2, v0, Lac/a$c;->l:Ljava/lang/Object;

    iput-object p1, v0, Lac/a$c;->m:Ljava/lang/Object;

    iput v4, v0, Lac/a$c;->p:I

    invoke-virtual {p2, p1, v0}, Lcc/f;->n(Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p1
    :try_end_5
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_5} :catch_4

    if-ne p1, v1, :cond_6

    return-object v1

    :catch_4
    move-exception p2

    move-object v0, v2

    :goto_3
    iget-object v0, v0, Lac/a;->c:Lec/a;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "can\'t move "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {v0, p1}, Lec/a;->d(Ljava/lang/String;)V

    :cond_6
    :goto_4
    sget-object p1, Lz60/h0;->a:Lz60/h0;

    return-object p1
.end method

.method private final g(Le70/d;)Ljava/lang/Object;
    .locals 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Le70/d<",
            "-",
            "Lz60/h0;",
            ">;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    instance-of v0, p1, Lac/a$d;

    if-eqz v0, :cond_0

    move-object v0, p1

    check-cast v0, Lac/a$d;

    iget v1, v0, Lac/a$d;->o:I

    const/high16 v2, -0x80000000

    and-int v3, v1, v2

    if-eqz v3, :cond_0

    sub-int/2addr v1, v2

    iput v1, v0, Lac/a$d;->o:I

    goto :goto_0

    :cond_0
    new-instance v0, Lac/a$d;

    invoke-direct {v0, p0, p1}, Lac/a$d;-><init>(Lac/a;Le70/d;)V

    :goto_0
    iget-object p1, v0, Lac/a$d;->m:Ljava/lang/Object;

    invoke-static {}, Lf70/b;->f()Ljava/lang/Object;

    move-result-object v1

    iget v2, v0, Lac/a$d;->o:I

    packed-switch v2, :pswitch_data_0

    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "call to \'resume\' before \'invoke\' with coroutine"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    :pswitch_0
    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    goto/16 :goto_7

    :pswitch_1
    iget-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    check-cast v2, Lac/a;

    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    goto/16 :goto_6

    :pswitch_2
    iget-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    check-cast v2, Lac/a;

    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    goto :goto_5

    :pswitch_3
    iget-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    check-cast v2, Lac/a;

    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    goto :goto_4

    :pswitch_4
    iget-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    check-cast v2, Lac/a;

    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    goto :goto_3

    :pswitch_5
    iget-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    check-cast v2, Lac/a;

    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    goto :goto_2

    :pswitch_6
    iget-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    check-cast v2, Lac/a;

    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    goto :goto_1

    :pswitch_7
    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    sget-object p1, Lhc/f$a;->d:Lhc/f$a;

    iput-object p0, v0, Lac/a$d;->l:Ljava/lang/Object;

    const/4 v2, 0x1

    iput v2, v0, Lac/a$d;->o:I

    invoke-direct {p0, p1, v0}, Lac/a;->f(Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_1

    return-object v1

    :cond_1
    move-object v2, p0

    :goto_1
    sget-object p1, Lhc/f$a;->e:Lhc/f$a;

    iput-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    const/4 v3, 0x2

    iput v3, v0, Lac/a$d;->o:I

    invoke-direct {v2, p1, v0}, Lac/a;->f(Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_2

    return-object v1

    :cond_2
    :goto_2
    sget-object p1, Lhc/f$a;->c:Lhc/f$a;

    iput-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    const/4 v3, 0x3

    iput v3, v0, Lac/a$d;->o:I

    invoke-direct {v2, p1, v0}, Lac/a;->f(Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_3

    return-object v1

    :cond_3
    :goto_3
    sget-object p1, Lhc/f$a;->f:Lhc/f$a;

    iput-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    const/4 v3, 0x4

    iput v3, v0, Lac/a$d;->o:I

    invoke-direct {v2, p1, v0}, Lac/a;->f(Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_4

    return-object v1

    :cond_4
    :goto_4
    sget-object p1, Lhc/f$a;->g:Lhc/f$a;

    iput-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    const/4 v3, 0x5

    iput v3, v0, Lac/a$d;->o:I

    invoke-direct {v2, p1, v0}, Lac/a;->f(Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_5

    return-object v1

    :cond_5
    :goto_5
    sget-object p1, Lhc/f$a;->h:Lhc/f$a;

    iput-object v2, v0, Lac/a$d;->l:Ljava/lang/Object;

    const/4 v3, 0x6

    iput v3, v0, Lac/a$d;->o:I

    invoke-direct {v2, p1, v0}, Lac/a;->f(Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_6

    return-object v1

    :cond_6
    :goto_6
    sget-object p1, Lhc/f$a;->i:Lhc/f$a;

    const/4 v3, 0x0

    iput-object v3, v0, Lac/a$d;->l:Ljava/lang/Object;

    const/4 v3, 0x7

    iput v3, v0, Lac/a$d;->o:I

    invoke-direct {v2, p1, v0}, Lac/a;->f(Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_7

    return-object v1

    :cond_7
    :goto_7
    sget-object p1, Lz60/h0;->a:Lz60/h0;

    return-object p1

    nop

    :pswitch_data_0
    .packed-switch 0x0
        :pswitch_7
        :pswitch_6
        :pswitch_5
        :pswitch_4
        :pswitch_3
        :pswitch_2
        :pswitch_1
        :pswitch_0
    .end packed-switch
.end method


# virtual methods
.method public final d(Le70/d;)Ljava/lang/Object;
    .locals 5
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Le70/d<",
            "-",
            "Lz60/h0;",
            ">;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    instance-of v0, p1, Lac/a$a;

    if-eqz v0, :cond_0

    move-object v0, p1

    check-cast v0, Lac/a$a;

    iget v1, v0, Lac/a$a;->o:I

    const/high16 v2, -0x80000000

    and-int v3, v1, v2

    if-eqz v3, :cond_0

    sub-int/2addr v1, v2

    iput v1, v0, Lac/a$a;->o:I

    goto :goto_0

    :cond_0
    new-instance v0, Lac/a$a;

    invoke-direct {v0, p0, p1}, Lac/a$a;-><init>(Lac/a;Le70/d;)V

    :goto_0
    iget-object p1, v0, Lac/a$a;->m:Ljava/lang/Object;

    invoke-static {}, Lf70/b;->f()Ljava/lang/Object;

    move-result-object v1

    iget v2, v0, Lac/a$a;->o:I

    const/4 v3, 0x2

    const/4 v4, 0x1

    if-eqz v2, :cond_3

    if-eq v2, v4, :cond_2

    if-ne v2, v3, :cond_1

    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    goto :goto_2

    :cond_1
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "call to \'resume\' before \'invoke\' with coroutine"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    :cond_2
    iget-object v2, v0, Lac/a$a;->l:Ljava/lang/Object;

    check-cast v2, Lac/a;

    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    goto :goto_1

    :cond_3
    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    iput-object p0, v0, Lac/a$a;->l:Ljava/lang/Object;

    iput v4, v0, Lac/a$a;->o:I

    invoke-direct {p0, v0}, Lac/a;->e(Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_4

    return-object v1

    :cond_4
    move-object v2, p0

    :goto_1
    const/4 p1, 0x0

    iput-object p1, v0, Lac/a$a;->l:Ljava/lang/Object;

    iput v3, v0, Lac/a$a;->o:I

    invoke-direct {v2, v0}, Lac/a;->g(Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_5

    return-object v1

    :cond_5
    :goto_2
    sget-object p1, Lz60/h0;->a:Lz60/h0;

    return-object p1
.end method
