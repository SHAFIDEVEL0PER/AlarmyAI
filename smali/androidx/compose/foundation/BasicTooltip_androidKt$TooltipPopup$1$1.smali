.class final Landroidx/compose/foundation/BasicTooltip_androidKt$TooltipPopup$1$1;
.super Lkotlin/jvm/internal/z;
.source "SourceFile"

# interfaces
.implements Lo70/a;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Landroidx/compose/foundation/BasicTooltip_androidKt;->b(Landroidx/compose/ui/window/PopupPositionProvider;Landroidx/compose/foundation/BasicTooltipState;Lkotlinx/coroutines/l0;ZLo70/p;Landroidx/compose/runtime/Composer;I)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = null
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Lkotlin/jvm/internal/z;",
        "Lo70/a<",
        "Lz60/h0;",
        ">;"
    }
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000\u0008\n\u0002\u0018\u0002\n\u0002\u0008\u0003\u0010\u0003\u001a\u00020\u0000H\n\u00a2\u0006\u0004\u0008\u0001\u0010\u0002"
    }
    d2 = {
        "Lz60/h0;",
        "invoke",
        "()V",
        "<anonymous>"
    }
    k = 0x3
    mv = {
        0x1,
        0x8,
        0x0
    }
.end annotation


# instance fields
.field final synthetic h:Landroidx/compose/foundation/BasicTooltipState;

.field final synthetic i:Lkotlinx/coroutines/l0;


# direct methods
.method constructor <init>(Landroidx/compose/foundation/BasicTooltipState;Lkotlinx/coroutines/l0;)V
    .locals 0

    iput-object p1, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$TooltipPopup$1$1;->h:Landroidx/compose/foundation/BasicTooltipState;

    iput-object p2, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$TooltipPopup$1$1;->i:Lkotlinx/coroutines/l0;

    const/4 p1, 0x0

    invoke-direct {p0, p1}, Lkotlin/jvm/internal/z;-><init>(I)V

    return-void
.end method


# virtual methods
.method public bridge synthetic invoke()Ljava/lang/Object;
    .locals 1

    .line 1
    invoke-virtual {p0}, Landroidx/compose/foundation/BasicTooltip_androidKt$TooltipPopup$1$1;->invoke()V

    sget-object v0, Lz60/h0;->a:Lz60/h0;

    return-object v0
.end method

.method public final invoke()V
    .locals 7

    iget-object v0, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$TooltipPopup$1$1;->h:Landroidx/compose/foundation/BasicTooltipState;

    .line 2
    invoke-interface {v0}, Landroidx/compose/foundation/BasicTooltipState;->isVisible()Z

    move-result v0

    if-eqz v0, :cond_0

    iget-object v1, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$TooltipPopup$1$1;->i:Lkotlinx/coroutines/l0;

    const/4 v2, 0x0

    const/4 v3, 0x0

    .line 3
    new-instance v4, Landroidx/compose/foundation/BasicTooltip_androidKt$TooltipPopup$1$1$1;

    iget-object v0, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$TooltipPopup$1$1;->h:Landroidx/compose/foundation/BasicTooltipState;

    const/4 v5, 0x0

    invoke-direct {v4, v0, v5}, Landroidx/compose/foundation/BasicTooltip_androidKt$TooltipPopup$1$1$1;-><init>(Landroidx/compose/foundation/BasicTooltipState;Le70/d;)V

    const/4 v5, 0x3

    const/4 v6, 0x0

    invoke-static/range {v1 .. v6}, Lkotlinx/coroutines/i;->d(Lkotlinx/coroutines/l0;Le70/g;Lkotlinx/coroutines/n0;Lo70/p;ILjava/lang/Object;)Lkotlinx/coroutines/y1;

    :cond_0
    return-void
.end method
