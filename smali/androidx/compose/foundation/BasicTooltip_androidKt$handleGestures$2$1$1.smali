.class final Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;
.super Lkotlin/coroutines/jvm/internal/k;
.source "SourceFile"

# interfaces
.implements Lo70/p;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1;->invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = null
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Lkotlin/coroutines/jvm/internal/k;",
        "Lo70/p<",
        "Landroidx/compose/ui/input/pointer/AwaitPointerEventScope;",
        "Le70/d<",
        "-",
        "Lz60/h0;",
        ">;",
        "Ljava/lang/Object;",
        ">;"
    }
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000\n\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\u0010\u0002\u001a\u00020\u0001*\u00020\u0000H\u008a@"
    }
    d2 = {
        "Landroidx/compose/ui/input/pointer/AwaitPointerEventScope;",
        "Lz60/h0;",
        "<anonymous>"
    }
    k = 0x3
    mv = {
        0x1,
        0x8,
        0x0
    }
.end annotation

.annotation runtime Lkotlin/coroutines/jvm/internal/f;
    c = "androidx.compose.foundation.BasicTooltip_androidKt$handleGestures$2$1$1"
    f = "BasicTooltip.android.kt"
    l = {
        0xb9
    }
    m = "invokeSuspend"
.end annotation


# instance fields
.field l:Ljava/lang/Object;

.field m:I

.field private synthetic n:Ljava/lang/Object;

.field final synthetic o:Lkotlinx/coroutines/l0;

.field final synthetic p:Landroidx/compose/foundation/BasicTooltipState;


# direct methods
.method constructor <init>(Lkotlinx/coroutines/l0;Landroidx/compose/foundation/BasicTooltipState;Le70/d;)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Lkotlinx/coroutines/l0;",
            "Landroidx/compose/foundation/BasicTooltipState;",
            "Le70/d<",
            "-",
            "Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;",
            ">;)V"
        }
    .end annotation

    iput-object p1, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->o:Lkotlinx/coroutines/l0;

    iput-object p2, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->p:Landroidx/compose/foundation/BasicTooltipState;

    const/4 p1, 0x2

    invoke-direct {p0, p1, p3}, Lkotlin/coroutines/jvm/internal/k;-><init>(ILe70/d;)V

    return-void
.end method


# virtual methods
.method public final create(Ljava/lang/Object;Le70/d;)Le70/d;
    .locals 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/Object;",
            "Le70/d<",
            "*>;)",
            "Le70/d<",
            "Lz60/h0;",
            ">;"
        }
    .end annotation

    new-instance v0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;

    iget-object v1, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->o:Lkotlinx/coroutines/l0;

    iget-object v2, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->p:Landroidx/compose/foundation/BasicTooltipState;

    invoke-direct {v0, v1, v2, p2}, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;-><init>(Lkotlinx/coroutines/l0;Landroidx/compose/foundation/BasicTooltipState;Le70/d;)V

    iput-object p1, v0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->n:Ljava/lang/Object;

    return-object v0
.end method

.method public final f(Landroidx/compose/ui/input/pointer/AwaitPointerEventScope;Le70/d;)Ljava/lang/Object;
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroidx/compose/ui/input/pointer/AwaitPointerEventScope;",
            "Le70/d<",
            "-",
            "Lz60/h0;",
            ">;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    invoke-virtual {p0, p1, p2}, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->create(Ljava/lang/Object;Le70/d;)Le70/d;

    move-result-object p1

    check-cast p1, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;

    sget-object p2, Lz60/h0;->a:Lz60/h0;

    invoke-virtual {p1, p2}, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    return-object p1
.end method

.method public bridge synthetic invoke(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
    .locals 0

    check-cast p1, Landroidx/compose/ui/input/pointer/AwaitPointerEventScope;

    check-cast p2, Le70/d;

    invoke-virtual {p0, p1, p2}, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->f(Landroidx/compose/ui/input/pointer/AwaitPointerEventScope;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    return-object p1
.end method

.method public final invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;
    .locals 14

    invoke-static {}, Lf70/b;->f()Ljava/lang/Object;

    move-result-object v0

    iget v1, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->m:I

    const/4 v2, 0x1

    if-eqz v1, :cond_1

    if-ne v1, v2, :cond_0

    iget-object v1, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->l:Ljava/lang/Object;

    check-cast v1, Landroidx/compose/ui/input/pointer/PointerEventPass;

    iget-object v3, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->n:Ljava/lang/Object;

    check-cast v3, Landroidx/compose/ui/input/pointer/AwaitPointerEventScope;

    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    move-object v4, v3

    move-object v3, v1

    move-object v1, v0

    move-object v0, p0

    goto :goto_1

    :cond_0
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "call to \'resume\' before \'invoke\' with coroutine"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    :cond_1
    invoke-static {p1}, Lz60/t;->b(Ljava/lang/Object;)V

    iget-object p1, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->n:Ljava/lang/Object;

    check-cast p1, Landroidx/compose/ui/input/pointer/AwaitPointerEventScope;

    sget-object v1, Landroidx/compose/ui/input/pointer/PointerEventPass;->c:Landroidx/compose/ui/input/pointer/PointerEventPass;

    move-object v3, p1

    move-object p1, p0

    :goto_0
    iput-object v3, p1, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->n:Ljava/lang/Object;

    iput-object v1, p1, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->l:Ljava/lang/Object;

    iput v2, p1, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->m:I

    invoke-interface {v3, v1, p1}, Landroidx/compose/ui/input/pointer/AwaitPointerEventScope;->f2(Landroidx/compose/ui/input/pointer/PointerEventPass;Le70/d;)Ljava/lang/Object;

    move-result-object v4

    if-ne v4, v0, :cond_2

    return-object v0

    :cond_2
    move-object v13, v0

    move-object v0, p1

    move-object p1, v4

    move-object v4, v3

    move-object v3, v1

    move-object v1, v13

    :goto_1
    check-cast p1, Landroidx/compose/ui/input/pointer/PointerEvent;

    invoke-virtual {p1}, Landroidx/compose/ui/input/pointer/PointerEvent;->c()Ljava/util/List;

    move-result-object v5

    const/4 v6, 0x0

    invoke-interface {v5, v6}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Landroidx/compose/ui/input/pointer/PointerInputChange;

    invoke-virtual {v5}, Landroidx/compose/ui/input/pointer/PointerInputChange;->n()I

    move-result v5

    sget-object v6, Landroidx/compose/ui/input/pointer/PointerType;->b:Landroidx/compose/ui/input/pointer/PointerType$Companion;

    invoke-virtual {v6}, Landroidx/compose/ui/input/pointer/PointerType$Companion;->b()I

    move-result v6

    invoke-static {v5, v6}, Landroidx/compose/ui/input/pointer/PointerType;->h(II)Z

    move-result v5

    if-eqz v5, :cond_4

    invoke-virtual {p1}, Landroidx/compose/ui/input/pointer/PointerEvent;->f()I

    move-result p1

    sget-object v5, Landroidx/compose/ui/input/pointer/PointerEventType;->b:Landroidx/compose/ui/input/pointer/PointerEventType$Companion;

    invoke-virtual {v5}, Landroidx/compose/ui/input/pointer/PointerEventType$Companion;->a()I

    move-result v6

    invoke-static {p1, v6}, Landroidx/compose/ui/input/pointer/PointerEventType;->j(II)Z

    move-result v6

    if-eqz v6, :cond_3

    iget-object v7, v0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->o:Lkotlinx/coroutines/l0;

    const/4 v8, 0x0

    const/4 v9, 0x0

    new-instance v10, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1$1;

    iget-object p1, v0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->p:Landroidx/compose/foundation/BasicTooltipState;

    const/4 v5, 0x0

    invoke-direct {v10, p1, v5}, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1$1;-><init>(Landroidx/compose/foundation/BasicTooltipState;Le70/d;)V

    const/4 v11, 0x3

    const/4 v12, 0x0

    invoke-static/range {v7 .. v12}, Lkotlinx/coroutines/i;->d(Lkotlinx/coroutines/l0;Le70/g;Lkotlinx/coroutines/n0;Lo70/p;ILjava/lang/Object;)Lkotlinx/coroutines/y1;

    goto :goto_2

    :cond_3
    invoke-virtual {v5}, Landroidx/compose/ui/input/pointer/PointerEventType$Companion;->b()I

    move-result v5

    invoke-static {p1, v5}, Landroidx/compose/ui/input/pointer/PointerEventType;->j(II)Z

    move-result p1

    if-eqz p1, :cond_4

    iget-object p1, v0, Landroidx/compose/foundation/BasicTooltip_androidKt$handleGestures$2$1$1;->p:Landroidx/compose/foundation/BasicTooltipState;

    invoke-interface {p1}, Landroidx/compose/foundation/BasicTooltipState;->dismiss()V

    :cond_4
    :goto_2
    move-object p1, v0

    move-object v0, v1

    move-object v1, v3

    move-object v3, v4

    goto :goto_0
.end method
