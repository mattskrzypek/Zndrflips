package ca.skrzypek.zndrflips.play.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import ca.skrzypek.zndrflips.play.ZndrflipsApp
import ca.skrzypek.zndrflips.play.data.ZndrflipsStateReducer
import ca.skrzypek.zndrflips.play.domain.CoinEngine
import ca.skrzypek.zndrflips.play.domain.CoinSide
import ca.skrzypek.zndrflips.play.domain.FlipMode
import ca.skrzypek.zndrflips.play.domain.SecureCoinRng
import ca.skrzypek.zndrflips.play.domain.ThumbResolutionMode

class FlipCoinWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val repo = ZndrflipsApp.getRepository(context)
        val engine = (context.applicationContext as? ZndrflipsApp)?.coinEngine
            ?: CoinEngine(SecureCoinRng())

        repo.updateState { current ->
            val outcome = engine.flipSingle(
                calledSide = current.calledSide,
                thumbs = current.thumbs,
                resolutionMode = ThumbResolutionMode.AUTO_WIN,
                forMode = FlipMode.QUICK,
            ) as CoinEngine.SingleFlipOutcome.Resolved

            ZndrflipsStateReducer.recordSingleRoll(
                state = current,
                detail = outcome.detail,
                mode = FlipMode.QUICK,
            )
        }
    }
}

class SelectHeadsWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        ZndrflipsApp.getRepository(context).updateState { it.copy(calledSide = CoinSide.HEADS) }
    }
}

class SelectTailsWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        ZndrflipsApp.getRepository(context).updateState { it.copy(calledSide = CoinSide.TAILS) }
    }
}

class CycleThumbsWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        ZndrflipsApp.getRepository(context).updateState { current ->
            val next = if (current.thumbs >= 4) 0 else current.thumbs + 1
            current.copy(thumbs = next)
        }
    }
}
